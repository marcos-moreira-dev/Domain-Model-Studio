# Tanda 024 — Interfaz de perfiles, overrides y avisos accionables

## Objetivo

Hacer visible y editable el perfil versionado real de cada módulo/source root durante la vista previa de importación, sin convertir la barra de estado en un resumen pasivo. Los overrides quedan acotados por `sourceRootId + technologyId`, conservan la versión detectada como evidencia y se reevaluan antes de generar UML.

## Contrato de overrides

Se introduce `SourceCompatibilityOverride`:

- `sourceRootId`
- `technologyId`
- `requestedVersion`

La identidad del override es `sourceRootId::technologyId`. Una versión fijada para un módulo no se propaga a otros módulos del mismo lenguaje.

`SourceCodeImportRequest` conserva el constructor previo de tres argumentos y añade una lista de overrides explícitos. Los overrides por source root tienen prioridad sobre la preferencia global de lenguaje heredada de tandas anteriores.

## Detección y aplicación

`DetectSourceCompatibilityProfilesUseCase` aplica:

1. autodetección por descriptor real;
2. preferencias globales de lenguaje heredadas;
3. overrides explícitos por source root y tecnología.

La versión detectada no se destruye. El `VersionedTechnologySelection` conserva:

- `detectedVersion`
- `requestedVersion`
- confianza
- evidencia previa
- evidencia `USER_OVERRIDE`

Un override que ya no coincide con un source root o tecnología existente no se ignora silenciosamente: produce warning técnico y aviso accionable.

## Vista previa enriquecida

`SourceCodeImportPreview` ahora puede transportar:

- `compatibilityProfiles`
- `actionableNotices`
- `compatibilityCatalogSource`

Cada `SourceCompatibilityProfileReview` combina:

- perfil detectado;
- evaluación contra el catálogo activo.

`PreviewSourceCodeImportUseCase` comparte el mismo detector de perfiles que la importación real y carga la misma fotografía activa del catálogo. Así se evita que la UI muestre una versión distinta de la que luego usa el parser.

## Avisos accionables

Se introducen:

- `CompatibilityProfileNotice`
- `CompatibilityProfileNoticeSeverity`
- `CompatibilityProfileNoticeFactory`

Se elevan únicamente situaciones que requieren intervención:

- `INCOMPATIBLE`: combinación fuera del rango del catálogo;
- `DEGRADED`: autodetección fallida o análisis degradado relevante;
- `AMBIGUOUS`: versión efectiva ausente, cobertura desconocida u override huérfano;
- `RECOVERY`: recuperación desde backup o problema del catálogo persistido.

Cada aviso exige:

- mensaje;
- acción sugerida;
- referencia opcional.

Los perfiles compatibles no generan ruido.

## Interfaz JavaFX

La vista previa incorpora una pestaña `Perfiles y overrides` mediante `SourceCompatibilityProfilesPane`.

La tabla muestra por perfil:

- módulo/source root;
- lenguaje;
- versión detectada;
- versión efectiva;
- modo;
- evaluación.

Para el perfil seleccionado se puede:

- elegir una tecnología concreta;
- revisar evidencia;
- aplicar override local;
- restaurar autodetección para ese override;
- reevaluar inmediatamente perfiles y avisos.

La reevaluación usa nuevamente `PreviewSourceCodeImportUseCase`, por lo que el resultado visual se recalcula con el mismo catálogo y detector del pipeline real.

## Política de barra de estado

En la ruta de importación desde código se eliminan mensajes pasivos de:

- cancelación del chooser;
- cancelación de la vista previa;
- progreso repetitivo;
- “abriendo editor”;
- resumen final exitoso.

El progreso sigue visible en su diálogo dedicado.

Se conservan mensajes realmente útiles/accionables, por ejemplo:

- no se detectaron archivos importables;
- no se pudo preparar la vista previa;
- fallo de importación;
- memoria insuficiente.

No se publican versiones, revisiones ni resúmenes pasivos en la barra de estado.

## Wiring

`ApplicationServicesFactory` crea una única instancia de `DetectSourceCompatibilityProfilesUseCase` y la comparte entre:

- `SourceCodeProjectParserUseCase`
- `PreviewSourceCodeImportUseCase`

La vista previa recibe además `LoadSourceCompatibilityCatalogUseCase`.

## Tests añadidos

- `SourceCompatibilityOverridePerRootTest`
- `CompatibilityProfileNoticeFactoryTest`
- `PreviewSourceCodeImportCompatibilityTest`
- `Tanda024CompatibilityProfilesUiSourceTest`

Cobertura principal:

- overrides independientes por source root;
- preservación de versión detectada;
- evidencia `USER_OVERRIDE`;
- override huérfano visible;
- incompatibilidad convertida en acción concreta;
- recuperación de catálogo accionable;
- preview con perfiles/evaluación;
- wiring UI real;
- ausencia de contaminación pasiva de status bar en la ruta de importación.

## Validación local ejecutada

- compilación `javac --release 21` de `application/sourcecode + infrastructure/sourcecode`;
- compilación ampliada de todo el proyecto no JavaFX, incluido `ApplicationServicesFactory`;
- compilación de las clases JavaFX nuevas contra stubs mínimos de API para validar contratos/sintaxis;
- compilación de los tests nuevos contra stubs JUnit mínimos;
- compilación focalizada de tests previos de perfiles/pipeline;
- harness funcional real `DMS024_OK checks=7` con detectores de filesystem;
- auditoría source de política de status bar;
- archivos nuevos de producción por debajo de 450 líneas.

## Fuera de alcance deliberado

- persistencia permanente de overrides por proyecto: no se fuerza sin definir antes ownership y ciclo de vida;
- actualización remota automática del catálogo;
- refactorización global de monolitos preexistentes;
- regresión del lienzo en blanco: Tanda 033.
