# Tanda 005 — Despliegue técnico: ambientes, nodos, servicios y notas

## Objetivo

Separar profesionalmente el diagrama `technical-deployment` para que no se lea como una mezcla de C4 Contenedores, notas administrativas y ambientes anidados.

El diagrama de despliegue técnico debe responder:

- dónde corre cada pieza;
- qué ambiente representa;
- qué equipo, servidor, servicio, base, red o artefacto participa;
- cómo se conectan las piezas;
- qué información es solo observación operativa y no nodo visual.

## Cambios de código

### 1. Semántica profesional de despliegue

Se agregó:

```text
application/architecture/TechnicalDeploymentProfessionalSemantics
```

Reglas cubiertas:

- detectar abstracciones C4 dentro de despliegue;
- detectar credenciales, secretos, políticas y pruebas modeladas erróneamente como nodos;
- detectar flechas ambiente → ambiente que sugieren anidamiento falso;
- detectar dirección sospechosa de relaciones `Aloja`;
- detectar dirección sospechosa de relaciones `Se despliega en`.

### 2. Validación del diagrama

`ArchitectureDiagramValidationPolicy` ahora invoca validación específica de despliegue técnico.

Advertencias nuevas:

- ambientes conectados como si fueran jerarquía;
- credenciales o reglas operativas como nodos;
- abstracciones C4 en un diagrama de despliegue;
- servicios, bases o artefactos sin relación clara de hosting/despliegue;
- dirección sospechosa de hosting/despliegue.

### 3. Importación Markdown

`ArchitectureMarkdownParser` ahora reconoce secciones profesionales:

```text
# Ambientes
# Clientes y estaciones
# Servidores y nodos
# Servicios y procesos
# Bases de datos
# Redes
# Artefactos y almacenamiento
# Conexiones
# Observaciones
```

También trata secciones como `Credenciales`, `Secretos`, `Supuestos`, `Restricciones`, `Consideraciones` o `Testcontainers` como notas, no como nodos falsos.

### 4. Exportación Markdown

`ArchitectureMarkdownExporter` dejó de colapsar todo en `# Nodos`.

Ahora exporta el despliegue técnico por secciones profesionales:

```text
# Ambientes
# Clientes y estaciones
# Servidores y nodos
# Servicios y procesos
# Bases de datos
# Redes
# Artefactos y almacenamiento
# Conexiones
```

### 5. Gramática y ejemplos oficiales

Se actualizó:

```text
src/main/resources/ai-resources/15_despliegue_tecnico_gramatica.md
examples/markdown/diagramas/technical_deployment_piloto_minimo.md
examples/markdown/diagramas/technical_deployment_uens_gordito.md
examples/markdown/plantillas/technical_deployment.md
```

Y sus copias en `src/main/resources/ai-resources/official-markdown`.

## Tests agregados o reforzados

```text
TechnicalDeploymentProfessionalSemanticsTest
ArchitectureDiagramValidationPolicyTest
ArchitectureMarkdownParserExporterTest
Tanda005TechnicalDeploymentProfessionalSourceTest
```

## Criterio de cierre

Esta tanda queda cerrada cuando:

- el ejemplo mínimo de despliegue importa por secciones;
- el ejemplo UENS importa sin convertir observaciones en nodos;
- el exportador conserva secciones profesionales;
- el validador advierte ambientes anidados, notas operativas como nodos y hosting invertido;
- `mvn test` pasa en entorno local.
