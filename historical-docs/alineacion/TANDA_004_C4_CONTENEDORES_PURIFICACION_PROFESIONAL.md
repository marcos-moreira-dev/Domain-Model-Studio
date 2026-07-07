# Tanda 004 — C4 Contenedores: purificación profesional

Estado: implementada en esta copia de trabajo.  
Alcance: C4 Contenedores, importación Markdown de arquitectura, ejemplos oficiales, recursos IA, validación semántica y SVG especializado.

## Objetivo

Separar de forma más profesional el nivel C4 Contenedores del nivel Despliegue técnico y de los detalles internos de implementación.

Regla base:

```txt
En C4, "contenedor" significa aplicación, proceso/servicio desplegable o almacén de datos principal.
No significa Docker Compose, servidor, puerto, red, clase, módulo, librería, JWT ni generador PDF embebido.
```

## Cambios técnicos

### 1. Semántica profesional C4

Se agregó:

```txt
application/architecture/C4ContainerProfessionalSemantics
```

Responsabilidades:

- aceptar aplicaciones, APIs, bases de datos, servicios externos y workers/procesos desplegables;
- detectar herramientas de despliegue como Docker Compose, Kubernetes, servidores, VPS, puertos, redes y similares;
- detectar detalles internos como JWT, tokens, librerías, módulos, controladores o generadores PDF embebidos;
- generar guía humana para el validador.

### 2. Validación de C4 Contenedores

`ArchitectureDiagramValidationPolicy` ahora agrega advertencias cuando C4 Contenedores incluye:

- herramientas de despliegue;
- infraestructura física/lógica;
- detalles internos del backend;
- relaciones hacia elementos que deberían ser notas o pertenecer a Despliegue técnico.

### 3. Importación Markdown de notas

`ArchitectureMarkdownParser` ya no convierte secciones como estas en nodos falsos:

```md
# Notas de alcance
# Observaciones
# Limitaciones
# Fuera de alcance
```

Los bullets de esas secciones pasan a `document.notes()`.

Esto evita que frases como “Los roles implementados...” o “No se modela correo...” aparezcan como contenedores visuales.

### 4. Clasificación de nodos técnicos

Se ajustó la heurística del parser:

- Docker Compose en C4 Contenedores se clasifica como artefacto sospechoso, no como contenedor normal.
- En despliegue técnico, “Servicio web piloto” queda como servicio y “Base de datos piloto” queda como base de datos, aunque contengan la palabra “piloto”.

### 5. Ejemplos y recursos IA

Se actualizaron los ejemplos oficiales duplicados en:

```txt
examples/markdown/diagramas/
examples/markdown/plantillas/
src/main/resources/ai-resources/official-markdown/diagramas/
src/main/resources/ai-resources/official-markdown/plantillas/
```

Cambios semánticos:

- el ejemplo mínimo ya no modela `Generador de reportes` como contenedor si es responsabilidad interna del backend;
- Docker/Docker Compose queda explícitamente como nota de despliegue técnico;
- el ejemplo UENS ya no modela `Seguridad JWT` como contenedor separado;
- la descarga de reportes pasa por la API, no desde la aplicación directo al almacén de archivos;
- el worker de reportes queda aceptado solo porque se describe como proceso desplegable.

### 6. Gramática IA

`04_c4_contexto_contenedores_gramatica.md` ahora advierte explícitamente:

- C4 Contenedores no es Docker;
- Docker Compose, VPS, puertos, redes y backups pertenecen a Despliegue técnico;
- JWT, filtros, controladores, módulos internos y generadores PDF embebidos no deben crearse como contenedores;
- reportes/PDF/autenticación solo son contenedor si son proceso, worker, servicio externo o pieza desplegable separada.

### 7. SVG documental

`SpecializedSvgModelFactory` ahora etiqueta conectores de arquitectura con clases más específicas:

```txt
connector-architecture-call
connector-architecture-data
connector-architecture-deployment
connector-architecture-integration
```

Esto deja preparado el SVG para distinguir llamadas, persistencia, despliegue e integración sin romper el exportador común.

## Tests agregados o reforzados

```txt
C4ContainerProfessionalSemanticsTest
ArchitectureDiagramValidationPolicyTest
ArchitectureMarkdownParserExporterTest
Tanda004C4ContainersProfessionalSourceTest
SpecializedVisualSvgDiagramExporterTest
```

Cobertura nueva:

- acepta app/API/BD/worker desplegable como C4 correcto;
- rechaza Docker Compose, JWT y generador PDF embebido como contenedores C4;
- verifica que notas de alcance no se importen como nodos;
- protege ejemplos oficiales contra regresiones semánticas;
- verifica clases SVG específicas para conectores C4.

## Validación realizada aquí

No hay Maven instalado en el entorno, por lo que no se ejecutó `mvn test` completo.

Sí se realizó:

```txt
javac focalizado de clases principales tocadas
javac focalizado de tests nuevos/reforzados usando stubs mínimos de JUnit
mini-runner reflectivo local: 18 tests PASS
prueba manual de importación de C4 mínimo, C4 UENS y despliegue técnico mínimo
```

## Criterio de aceptación local

En Windows/Linux con Maven:

```powershell
mvn -Dtest=C4ContainerProfessionalSemanticsTest test
mvn -Dtest=ArchitectureDiagramValidationPolicyTest test
mvn -Dtest=ArchitectureMarkdownParserExporterTest test
mvn -Dtest=Tanda004C4ContainersProfessionalSourceTest test
mvn -Dtest=SpecializedVisualSvgDiagramExporterTest test
mvn test
mvn javafx:run
```

Luego importar:

```txt
examples/markdown/diagramas/c4_containers_sistema_administrativo_minimo.md
examples/markdown/diagramas/c4_containers_uens_gordito.md
```

El resultado esperado es que las notas de alcance no aparezcan como cajas, y que C4 Contenedores muestre solo piezas principales de software.
