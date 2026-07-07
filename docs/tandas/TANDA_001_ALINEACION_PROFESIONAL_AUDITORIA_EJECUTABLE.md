# Tanda 001 — Alineación profesional y auditoría ejecutable

## Objetivo

Convertir la revisión profesional de Domain Model Studio en un contrato verificable por tests, sin reescribir todavía los workspaces grandes ni tocar el formato `.dms`.

La tanda consolida una primera barrera anti-fachada: el catálogo oficial no puede prometer creación, importación Markdown, recursos IA, ayuda teórica, salida visual, salida documental o exportaciones si no declara las piezas mínimas que sostienen esa promesa.

## Alcance aplicado

- Se agregó una auditoría ejecutable de alineación profesional en `application/alignment`.
- Se agregaron tests para que el catálogo oficial completo pase sin hallazgos.
- Se agregaron tests negativos con tipos artificiales rotos, para comprobar que el auditor sí detecta promesas falsas.
- Se agregaron tests de regresión para UML Secuencia, enfocados en que los mensajes no colapsen visualmente en una sola línea horizontal cuando llegan IDs visuales con prefijo.
- Se agregaron tests de importación para que secciones de alternativas en UML Secuencia no se vuelvan participantes falsos.
- Se dejaron candados fuente para el comando **Cerrar todos** agregado en shell/toolbar.

## Reglas profesionales congeladas

### Tipos disponibles

Todo tipo marcado como disponible debe declarar como mínimo:

- creación de proyecto;
- guardado `.dms`;
- reapertura `.dms`;
- política de toolbar/workspace.

### Importación Markdown

Todo tipo que importe Markdown debe declarar:

- gramática oficial;
- ejemplo mínimo oficial;
- ruta compatible con recursos IA cuando corresponda.

### Salida visual

Todo tipo con salida visual debe declarar:

- PNG para revisión rápida;
- SVG documental/vectorial;
- Markdown revisable.

Esto protege diagramas como UML Secuencia, UML Casos de uso, UML Estados, C4 Contexto, C4 Contenedores, Despliegue técnico, Mapa de módulos, Wireframes, Flujo de pantallas y Modelo conceptual.

### Salida documental pura

Todo tipo documental no visual debe declarar:

- Markdown;
- PDF.

Aplica principalmente a Levantamiento lógico y Diccionario de datos.

### Recursos IA y ayuda académica

Si un tipo declara recursos IA, debe estar anclado a una gramática oficial. Si declara ayuda teórica, debe tener tema académico declarado.

## Prioridades profesionales posteriores

1. **UML Secuencia**: fragmentos `alt/opt/loop/par`, filas temporales legibles, retornos por capa correcta y exportación SVG/PNG coherente.
2. **C4 Contenedores**: evitar confundir contenedor C4 con Docker Compose; mover infraestructura a despliegue cuando corresponda.
3. **Despliegue técnico**: separar ambientes reales, nodos, servicios, bases, respaldos y notas.
4. **UML Casos de uso**: límite del sistema, reducción de cruces, limpieza de `include/extend` cuando sean precondiciones.
5. **UML Estados**: estado inicial, etiquetas de transición y terminales explícitos.
6. **Mapa de módulos**: leyenda de dirección de dependencia y layout por capas.
7. **Shell multiproyecto**: revisar Guardar todo, Cerrar todos, exportar abiertos y consistencia de pestaña activa.

## Criterio de cierre de esta tanda

La tanda se considera cerrada cuando:

```txt
ProfessionalAlignmentAuditServiceTest
+ SequenceTimelineProfessionalSpacingTest
+ BehaviorSequenceAlternativeSectionImportTest
+ Tanda001ProfessionalAlignmentSourceTest
```

pasan junto con la suite existente.

## Comandos sugeridos en Windows

```powershell
mvn test
mvn -Dtest=ProfessionalAlignmentAuditServiceTest test
mvn -Dtest=SequenceTimelineProfessionalSpacingTest test
mvn -Dtest=BehaviorSequenceAlternativeSectionImportTest test
mvn -Dtest=Tanda001ProfessionalAlignmentSourceTest test
mvn javafx:run
```

## Límites de la tanda

No se toca todavía:

- formato `.dms`;
- rediseño completo de canvas;
- exportadores PNG/SVG globales;
- gramáticas oficiales de todos los tipos;
- layouts visuales grandes de C4/despliegue;
- reescritura de UML Secuencia completa.

La intención es dejar una primera red de seguridad para avanzar con bisturí en las siguientes tandas.
