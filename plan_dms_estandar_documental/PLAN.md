# Plan DMS — Estándar documental automático (documento de trabajo)

> **NO es documentación oficial.** Es el backlog vivo de “por ahora esto es lo que hay que hacer”.
> Repo: `Domain-Model-Studio` — cuenta personal `marcos-moreira-dev`, proyecto público/open-source.
> Fecha: 2026-12-28 · Estado: **en planificación** · No implementar hasta cerrar la sección 8.

---

## 0. Objetivo

Convertir Domain Model Studio en un **estándar documental**: el Markdown es la **fuente de verdad**, DMS lo dibuja y lo **reescribe al guardar**. El mapa del dominio es **completo** (todos los módulos), no una muestra representativa. La IA escribe el Markdown; el humano clica/edita; **no se necesita MCP**.

## 1. Principios (no negociables)

- **Clean code + tests:** hay 915 tests verdes; ningún frente los rompe. Todo cambio va con test.
- **Reutilizar componentes transversales existentes** (canvas común, layout, side-dock, manual, derivación). Solo se crea una pieza nueva si es transversal y no existe.
- **Texto-first:** `parse → serialize → parse → serialize` estable; parser↔exporter simétrico en los 19 tipos.
- **RAM vs disco:** undo/redo y portapapeles viven en RAM; el Markdown en disco se toca solo al guardar (escritura determinista).

## 2. Nomenclatura (aclarado)

- **DMS:** `com.marcosmoreira.domainmodelstudio` — **no se renombra** (personal, público).
- **Óptica:** empresa `MMDevCo`, repo aparte; ahí `mmd → mmdev` (`com.mmdev.optica`, appId `dev.mmdevco.optica`, marca `MMDev`). **Tarea externa a DMS.**

## 3. Documentación existente (fuente de diseño, no duplicar)

- `docs/arquitectura/` — canvas común canónico, viewport/zoom, sidebar único modular, shape render kits, exportación.
- `docs/alineacion/ALINEACION_005` — separación ayuda académica / operativa / recursos IA.
- `docs/alineacion/ALINEACION_008` — plan quirúrgico de correcciones (grafo lógico).
- `docs/tecnico/CONTRATO_IMPORTACION_MARKDOWN.md` — contrato de importación Markdown.
- `docs/ia/RECURSOS_IA.md` — recursos exportables para IA.
- `docs/tandas/` — historial de tandas (fuente de tests que podrían estar obsoletos).

## 4. Backlog de ejecución (frentes)

| # | Frente | Qué es | Dónde (ya existe) |
|---|---|---|---|
| F0 | **Contrato ida y vuelta** | Escritura de vuelta al guardar; simetría parser↔exporter; idempotencia y estabilidad de diff | `infrastructure.markdown` (parsers/exporters), `MarkdownProjectWriter` |
| F1 | **Bug de scroll** | Aislar el bucle `observar → redimensionar → recentrar` que cruza los ejes | `diagramcanvas` + `interactivecanvas` (viewport/policy) |
| F2 | **Texto y contención** | Medir texto, auto-tamaño de figuras, frontera de casos de uso, cajas de módulos | `VisualTextFitPolicy`, `DiagramBoundsCalculator`, shape kits |
| F3 | **Layout por familia** | Completar políticas de auto-orden semántico + enrutamiento sin solapamientos | `VisualLayoutService`, políticas `application.visual` |
| F4 | **Colecciones / instancias** | Cardinalidad (única/múltiple) en el catálogo; pestaña superior tipo + subpestañas | `domain.catalog`, `shell.tabs` |
| F5 | **Gramática completa** | Carriles BPMN, ramas de actividad, orden de secuencia, islas conceptuales | `infrastructure.markdown`, `domain.behavior` |
| F6 | **Mapa completo + trazabilidad** | Derivación de todos los artefactos + matriz CU→artefactos sin huecos | `application.logicalbusiness.derivation` |
| F7 | **Módulo de ayuda operativa** | Derivar ayuda de descriptores + figuras anotadas + recorrido guiado | `OperationalHelpCatalog`, `DiagramToolbarActionId`, `SideDockModuleId`, `ManualFigure*` |
| F8 | **Guía académica** | Teoría por tipo con etiqueta estándar/adaptación/propio + referencias + PDF | `application.theory`, `Manual*` |
| F9 | **Óptica (externo)** | Códigos CU en manual, estados/ramas, `mmd→mmdev` | repo Óptica (separado) |

## 5. Clasificación de tipos (para F8)

| Categoría | Tipos |
|---|---|
| **Estándar** | UML Casos de uso, Actividad, Secuencia, Estados, Clases · BPMN básico · C4 Contexto, C4 Contenedores · Despliegue técnico |
| **Adaptación DMS** | Modelo conceptual (Chen/Crow's foot) · Mapa de módulos · Flujo de pantallas · Flujo operativo · Wireframes |
| **Propio de DMS** | Levantamiento lógico · Grafo lógico · Grafo libre · Diccionario de datos · Roles/permisos |

## 6. Cardinalidad y regla de cobertura

- **Instancia única** (un artefacto cubre el dominio): Modelo conceptual, Diccionario, Mapa de módulos, Roles/permisos, C4 Contexto, C4 Contenedores, Despliegue, Levantamiento lógico, Grafo lógico, Grafo libre.
- **Múltiples instancias** (un artefacto por aspecto): Casos de uso (por módulo), Secuencia (por interacción crítica), Actividad (por proceso), Estados (por entidad), BPMN (por proceso), Flujo operativo (por flujo), Flujo de pantallas (por módulo), Wireframes (por pantalla), Clases (por módulo).

**Cobertura completa:** cada elemento queda trazado en el viewpoint que le corresponde, verificado con matriz CU→artefactos sin huecos.

> **2026-12-29 — Formalización del estándar de cobertura:** detalle en
> `ESTANDAR_COBERTURA_ARTEFACTOS.md`. **DMS es un producto para cualquier persona**: no trae
> etiquetas, perfiles ni reglas de MMDevCo por defecto. El estándar de uso de MMDevCo (qué
> tipos recomienda para sus productos, interno y sin entrega a cliente) vive en la
> **bitácora de empresa**. Si DMS ofrece cobertura documental, será **genérica, opcional y
> configurable por el usuario**, sin bloquear nunca. La cardinalidad (SINGLE/MULTIPLE) ya
> agrupa pestañas, pero **hoy no exige ni cuenta artefactos faltantes**. El inventario de
> unidades se propone desde el **Levantamiento lógico estructurado** (no texto libre) y es
> editable a mano; faltan el panel de cobertura genérico, avisos no bloqueantes, la
> derivación ampliada (G1–G6) y el versionado ya decidido: **versión por artefacto +
> manifiesto de producto** (G8).
> **Corrección Wireframe:** no es "1 por pantalla"; es **1 documento por módulo/aplicación
> con N pantallas dentro** (coincide con `WireframeDocument.screens()`), validadas contra
> el flujo de pantallas del módulo.

## 7. Estándar del módulo de ayuda (F7)

Ficha por tipo, 7 secciones: qué es · vocabulario · toolbar · dock derecho · cómo se trabaja · gestos/atajos · límites. Prototipo validado: **UML Secuencia** (Participante, Activación, Fragmento alt/opt/loop/par/break/critical/ref, Mensaje, Respuesta; dock: Estructura/Propiedades/Apariencia/Ayuda). Figuras anotadas programáticas (`ManualFigure*`) + recorrido guiado opcional.

## 8. Decisiones abiertas (5)

1. **Mapa completo** = cobertura total con trazabilidad (no “todos los diagramas para todos los CU”).
2. **Nomenclatura** = RESUELTA: DMS no se toca; `mmd→mmdev` solo en Óptica.
3. **Colecciones** = pestaña superior “tipo”, interior “instancias”.
4. **Layout persistente** = sí, se guardan posiciones manuales.
5. **Guía académica** = dentro de DMS **y** PDF exportable.

## 9. Orden de primer corte

`F0 (ida y vuelta) → F1 (scroll) → F2 (texto/contención)`, con tests antes de lo visual. Luego `F4 → F7 → F8 → F9`.

## 10. Estado

Implementación en curso (2026-12-29): F0–F8 ejecutados en todo o en su mayoría; traza viva en
`ESTADO_IMPLEMENTACION.md`. Formalizado el estándar de cobertura por producto/cliente en
`ESTANDAR_COBERTURA_ARTEFACTOS.md` (trabajo nuevo G1–G8, pendiente de implementar).
F3 (pulido visual de layout) queda parcial; F9 Óptica sigue diferido.
