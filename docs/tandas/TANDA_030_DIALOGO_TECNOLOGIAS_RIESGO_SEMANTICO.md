# Tanda 030 — Diálogo de tecnologías detectadas y riesgo semántico

## Objetivo

Hacer visible, antes de generar UML de clases, la diferencia entre:

1. una tecnología detectada;
2. una combinación de versiones compatible;
3. una semántica estructural realmente comprendida por DMS;
4. una dependencia desconocida que podría expresar estructura mediante una API propia.

La vista previa no afirma soporte total de un framework. Muestra capacidades concretas del catálogo semántico de la Tanda 029 y conserva evidencia de detección.

## Flujo

```text
carpeta de código
    ↓
escaneo de raíces y archivos
    ↓
perfiles de compatibilidad versionados
    +
inventario de dependencias declaradas
    ↓
resolución contra catálogo semántico
    ↓
revisión previa
    ├─ semántica estructural soportada
    ├─ análisis genérico del lenguaje
    ├─ sin impacto estructural esperado
    └─ riesgo estructural no soportado
    ↓
usuario revisa
    ↓
generación UML
```

## Inventario conservador

`FileSystemSourceTechnologyInventory` inspecciona descriptores sin ejecutar builds ni gestores de paquetes:

- `package.json`;
- `pom.xml` con XML endurecido;
- `build.gradle` y `build.gradle.kts` para coordenadas literales;
- `requirements.txt`;
- `pyproject.toml`.

Las tecnologías detectadas desde perfiles versionados también se incorporan a la revisión. Por tanto, el inventario no sustituye al detector de compatibilidad; lo complementa.

## Riesgo estructural desconocido

DMS no alerta por cada dependencia desconocida. Una librería genérica puede quedar como `DETECTED_GENERIC_ONLY`.

El nivel `UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT` se usa cuando hay una señal conservadora, por ejemplo:

- nombre asociado a ORM/modelado/persistencia/DI;
- decorador TypeScript importado desde una dependencia sin soporte;
- anotación Java observada desde un namespace externo;
- decorador Python observado desde una dependencia externa.

La señal no convierte la librería en framework soportado ni inventa relaciones. Solo indica que una API propia podría expresar estructura que el análisis estándar del lenguaje no comprende.

## Interfaz

`SourceCodeImportPreviewDialog` incorpora la pestaña:

```text
Tecnologías y riesgo
```

La tabla muestra:

- tecnología;
- source root;
- versión observada;
- nivel de soporte semántico;
- riesgo.

Al seleccionar una fila se muestran:

- identidad resuelta;
- coincidencia o no con el catálogo;
- capacidades concretas;
- limitaciones;
- cautelas;
- evidencia de detección.

Cuando existe riesgo estructural desconocido, el texto de revisión explica que DMS continuará con la semántica estándar del lenguaje y que el usuario debe revisar el diagrama antes de asumir completitud.

## Política de ruido

No toda dependencia no catalogada genera alarma.

Ejemplos esperados:

- `rxjs` sin señales estructurales propias → análisis genérico, informativo;
- `custom-orm-x` usado mediante `@Entity()` → riesgo estructural no soportado;
- `@angular/core` → soporte estructural catalogado;
- `Component` importado desde otra librería → no se trata como Angular.

## Barra de estado

La Tanda 030 no añade versiones, revisiones de catálogo, conteos ni resúmenes pasivos a la barra de estado. La revisión detallada vive en el diálogo previo a la importación.

## Seguridad y límites

- No se ejecuta Maven, Gradle, npm, pip ni Python.
- No se descargan dependencias.
- `pom.xml` se analiza con DTD y entidades externas deshabilitadas.
- Los source files usados para señales estructurales se leen con límites de cantidad y tamaño.
- Una señal heurística solo eleva riesgo; no crea clases ni conectores UML.

## Validación local

Se validó:

- compilación Java 21 del subsistema `application/sourcecode + infrastructure/sourcecode`;
- compilación del wiring de `ApplicationServicesFactory`;
- compilación de tests nuevos y contratos vecinos;
- compilación de la nueva superficie JavaFX contra contratos mínimos de la API usada;
- harness de inventario/resolución: `DMS030_OK checks=11`;
- harness de preview real: `DMS030_PREVIEW_OK checks=5`.
