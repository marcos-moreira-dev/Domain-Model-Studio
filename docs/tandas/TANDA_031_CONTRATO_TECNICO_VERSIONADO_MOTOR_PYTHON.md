# Tanda 031 — Contrato técnico versionado del motor Python

## Objetivo

Establecer el límite técnico del motor Python antes de implementar la extracción AST rica. La tanda evita dos errores de diseño:

1. confundir “hay un runtime Python instalado” con “DMS entiende estructuralmente Python”;
2. acoplar el futuro parser a Django, FastAPI, Celery u otra librería antes de resolver el lenguaje.

La regla sigue siendo:

```text
Python fuente
  ↓
worker local versionado
  ↓
protocolo explícito
  ↓
capacidad declarada
  ↓
extracción estructural solo cuando el worker la certifique
  ↓
modelo neutral
  ↓
UML
```

En esta tanda el worker **negocia el protocolo pero declara `structuralAnalysisAvailable=false`**. Por tanto, el registro puede explicar por qué Python todavía no genera clases, pero no selecciona el backend como parser usable.

## Contrato de protocolo

Versión inicial:

- `schemaVersion = 1`
- `protocolVersion = "1.0"`
- `engine.id = "dms-python-engine"`

Operaciones:

- `capabilities`
- `analyze`

Una petición `analyze` incluye:

- `requestId`;
- `sourceRoot`;
- versión Python solicitada;
- límites transmitidos al worker;
- lista de archivos con ruta absoluta, ruta relativa y tamaño.

El protocolo no envía comandos de build, dependencias a instalar ni instrucciones para ejecutar el proyecto.

## Identidad y capacidad

`PythonEngineIdentity` conserva:

- id del motor;
- versión del motor;
- versión del runtime Python;
- versión de protocolo;
- versión de schema.

`PythonEngineCapability` separa:

- worker disponible;
- análisis estructural disponible;
- rango de lenguaje declarado por el worker;
- features del motor;
- permiso de ejecutar proyecto;
- permiso de importar código del proyecto;
- findings.

La política rechaza un worker cuando:

- el protocolo no coincide;
- no existe runtime;
- el worker permite ejecución/imports del proyecto;
- la versión solicitada queda fuera del rango que el propio worker declare;
- la extracción estructural todavía no está disponible.

No existe una “última versión Python” hardcodeada en Java. El rango futuro será declarado por el worker que realmente analice AST.

## Aislamiento

El worker se inicia sin shell y con:

```text
-I
-S
-B
```

Además, el entorno elimina o neutraliza variables capaces de alterar la carga de Python, entre ellas:

- `PYTHONPATH`;
- `PYTHONHOME`;
- `PYTHONSTARTUP`;
- `PYTHONINSPECT`;
- `PYTHONBREAKPOINT`.

Se fuerza también:

- no user site;
- no bytecode;
- salida sin buffering;
- hash seed determinista.

El worker embebido de esta tanda no usa mecanismos de ejecución dinámica ni carga módulos del proyecto.

## Discovery de runtime

`DefaultPythonRuntimeLocator` busca conservadoramente:

1. override explícito `dms.python.executable` / `DMS_PYTHON_EXECUTABLE`;
2. Windows launcher `py -3`;
3. `python3`;
4. `python`.

No activa automáticamente:

- `.venv`;
- Poetry;
- pipenv;
- uv;
- entornos locales del proyecto.

La razón es evitar que la mera importación de código active hooks o dependencias no confiables del repositorio analizado.

## Límites

`PythonEngineExecutionPolicy` impone límites separados para:

- timeout de análisis;
- timeout de probe;
- cantidad de archivos;
- bytes fuente totales;
- bytes de request;
- stdout;
- stderr;
- terminación de descendientes.

`PythonAnalysisRequest` vuelve a validar que cada archivo permanezca dentro del `sourceRoot` y que el total de bytes no exceda el límite transmitido.

## Integración con el registro de parsers

`PythonEngineContractSourceCodeParserAdapter` está registrado para que DMS pueda explicar una negativa versionada y auditable. No se selecciona como parser mientras el worker declare:

```text
structuralAnalysisAvailable = false
```

Esto mejora el diagnóstico:

```text
No hay parser registrado para Python
```

pasa a ser, cuando el contrato puede negociarse:

```text
El backend Python Engine Protocol v1 no puede atender Python X.
El protocolo está disponible, pero la extracción estructural aún no está habilitada.
```

La tanda no inventa tipos, relaciones ni clases vacías para aparentar soporte.

## Catálogo semántico

La revisión del catálogo cambia a `2026.07.04.1` y añade `python` como:

```text
DETECTED_GENERIC_ONLY
```

Esto es deliberado. El contrato técnico existe, pero el catálogo todavía no declara semántica estructural Python soportada. La Tanda 032 será la que deba justificar el cambio de nivel con AST real.

## Worker embebido v1

`dms-python-engine-v1.py` responde:

- capacidades versionadas;
- diagnóstico estable para `analyze` mientras la extracción estructural no está habilitada.

Respuesta contractual actual:

```text
status = UNSUPPORTED
code = PYTHON_STRUCTURAL_ANALYSIS_UNAVAILABLE
```

No se usa fallback que fabrique clases por regex.

## Tests añadidos

- `PythonEngineCapabilityPolicyTest`
- `PythonAnalysisRequestTest`
- `PythonContractParserIntegrationTest`
- `PythonEngineProtocolJsonCodecTest`
- `PythonEngineContractSourceCodeParserAdapterTest`
- `ExternalPythonAnalysisEngineTest`
- `Tanda031PythonEngineContractSourceTest`

Cubren:

- separación runtime/análisis estructural;
- rechazo de protocolo incompatible;
- rango versionado declarado por worker;
- rutas fuera del root;
- límites de bytes;
- schema desconocido;
- respuesta `UNSUPPORTED` tipada;
- registro no seleccionable como parser;
- timeout;
- límite de stdout;
- flags de aislamiento;
- ausencia de ejecución/imports del proyecto;
- wiring de bootstrap;
- catálogo Python genérico.

## Validación local ejecutada

Se verificó:

- compilación `application/sourcecode + infrastructure/sourcecode` con Java 21;
- compilación amplia no JavaFX, incluido `ApplicationServicesFactory`;
- compilación de los tests nuevos contra contratos mínimos JUnit;
- worker real con Python local;
- protocolo real por stdin/stdout;
- timeout y límite de stdout con worker de prueba externo;
- carga del catálogo semántico con 7 perfiles.

Resultados de harness:

```text
DMS031_OK checks=7
DMS031_LIMITS_OK checks=4
DMS031_CATALOG_OK profiles=7
```

## Fuera de alcance deliberado

Esta tanda no implementa todavía:

- `ast.parse`;
- clases Python;
- métodos;
- herencia;
- typing;
- dataclasses;
- inferencia de relaciones;
- Django ORM;
- plugins de frameworks.

Esas responsabilidades quedan en las tandas posteriores y deben apoyarse en este contrato, no reemplazarlo con otro camino paralelo.
