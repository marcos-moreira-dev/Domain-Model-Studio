# Estándar de cobertura documental de productos (interno) — DMS

> Documento de trabajo del plan DMS. **Fecha: 2026-12-29.** Estado: **formalizado para implementar**.
> Depende de `PLAN.md` §6 (cardinalidad). El nombre anterior «Perfil de entrega» se retiró:
> **no hay entregables a cliente**.

## 0. Regla de alineación (principio de empresa)

Cada tipo de proyecto tiene una ficha canónica (categoría, cardinalidad, unidad de cobertura,
perfil documental). El código (catálogo, validaciones, layout, pestañas), la ayuda operativa
del tipo activo, la guía académica y el manual de usuario deben hablar de la **misma lógica**.
Ningún cambio de lógica se cierra si no queda alineado en los cuatro: código + ayuda operativa
+ guía académica + manual de usuario.

## 1. Qué se decidió (2026-12-29)

- Los diagramas de un producto (Óptica, etc.) son **documentación interna propia**, para que
  Marcos conozca y dirija el producto (incluso para hablar con clientes). **No se entregan al
  cliente**. Por eso no hay «copia por cliente»: hay **un Perfil documental por producto**.
- Domain Model Studio **abre cualquier proyecto y no bloquea** la edición ni la exportación.
  La disciplina de qué tipos usar es de la empresa. La cobertura es **sólo informativa**
  (semáforo: listo / faltante / opcional), no una cárcel.
- El estándar no se mide por «cuántos ejemplos tiene la guía», sino por cuántos artefactos del
  producto se esperan. La guía académica explica cada tipo una vez (una lámina por tema).
- El **inventario de unidades** se propone desde el **Levantamiento lógico** y es **editable a
  mano** (añadir/quitar unidades sueltas). Ver imagen explicativa:
  `notas/diagramas/inventario-unidades.png` (workspace de DSH, fuera del repo).

## 2. Perfil documental del producto

Lista de filas `tipo → unidad de cobertura → mínimo recomendado → prioridad` para cada
producto. Es interno y es la referencia para saber si falta algo. El estándar **no impide**
abrir un tipo fuera del perfil ni obliga a nada.

- Ejemplo: Óptica (producto de gestión de laboratorio óptico).
- Al crear un producto nuevo se parte de una plantilla (producto) y se ajusta.
- No hay «entrega al cliente» ni aceptación. Si algún día se entrega documentación, será una
  exportación puntual, no el objetivo del estándar.

## 3. Unidades de cobertura y mínimo recomendado

| Tipo (DiagramTypeId) | Cardinalidad | Unidad de cobertura | Regla recomendada |
|---|---|---|---|
| conceptual-model | SINGLE | dominio/producto | 1 modelo conceptual |
| data-dictionary | SINGLE | dominio/producto | 1 diccionario de datos |
| c4-context | SINGLE | producto | 1 si hay sistemas externos/actores |
| c4-containers | SINGLE | producto | 1 si hay arquitectura de software |
| technical-deployment | SINGLE | producto | 1 si hay despliegue previsto |
| admin-module-map | SINGLE | producto | 1 mapa de módulos |
| roles-permissions-map | SINGLE | producto | 1 matriz de roles y permisos |
| logical-business-intake | SINGLE | dominio/producto | 1 levantamiento lógico (fuente lógica) |
| logical-business-graph | SINGLE | dominio/producto | 1 grafo lógico del negocio |
| free-graph | SINGLE | libre | opcional; no cuenta para cobertura mínima |
| uml-use-case | MULTIPLE | módulo/frontera funcional | 1 por módulo; todos los módulos del mapa |
| uml-sequence | MULTIPLE | interacción crítica | 1 por interacción crítica (no por pantalla) |
| uml-activity | MULTIPLE | proceso/procedimiento | 1 por proceso relevante |
| uml-state | MULTIPLE | entidad con ciclo de vida | 1 por entidad que tenga estados/transiciones |
| uml-class | MULTIPLE | módulo técnico | 1 por módulo de software |
| bpmn-basic | MULTIPLE | proceso de negocio | 1 por proceso/procedimiento del negocio |
| operational-flow | MULTIPLE | flujo operativo | 1 por flujo operativo (as-is) |
| screen-flow | MULTIPLE | módulo/aplicación | 1 documento por módulo; dentro van sus pantallas y transiciones |
| admin-wireframes | MULTIPLE | módulo/aplicación | **1 documento por módulo con N pantallas dentro**; las pantallas mínimas son las del flujo de pantallas del mismo módulo |

### Wireframe (corrección 2026-12-29)

El modelo real (`WireframeDocument`) guarda **varias `WireframeScreen` dentro de un mismo
documento**. Entonces:

- **1 documento por módulo/aplicación**, con N pantallas dentro (no 1 documento por pantalla).
- **Es una maqueta estática**: se muestra en un solo workspace con sus botones, tablas y
  formularios, **sin comportamiento ni autoconfiguración**; pulsar un botón no hace nada.
- La cobertura sólo compara «pantallas del flujo de pantallas» contra «pantallas dibujadas».
- Falta implementar (G6): avisar «falta wireframe de la pantalla X del módulo Y».

## 4. Inventario de unidades (de dónde sale «N esperados»)

Para tipos MULTIPLE, «esperado» necesita una lista: el **inventario**.

- **Fuente narrativa**: Levantamiento lógico (lo que se escribe de la entrevista/notas/manual).
- **Se propone automáticamente** desde allí: módulos, interacciones críticas, procesos,
  entidades con ciclo de vida, pantallas por módulo, módulos técnicos.
- **Editable a mano**: se puede añadir/quitar una unidad puntual sin reescribir el
  levantamiento. Es un índice normalizado de IDs, no otro texto largo; así se controla la
  redundancia entre tipos.
- Sin inventario, la fila sólo puede decir «hay 1», no «faltan N».

Ejemplo: si el inventario de Óptica declara 4 interacciones críticas (crear orden, registrar
abono, enviar constancia, autorizar acceso), entonces **se esperan 4 secuencias**; hoy hay 1
(la de abono) → «faltan 3». Es ilustrativo; el inventario real lo confirmas tú.

## 5. Versiones: artefacto vs producto (propuesta a validar)

Cada componente (frontend, backend, base de datos, negocio digitalizado) tiene su ciclo. Por
eso no conviene que «todo tenga el mismo número» ni reescribir todo por un cambio puntual.

Propuesta estándar (configuration management / baseline):

1. **Cada artefacto tiene su propia versión** (revisión): p. ej. «Secuencia Registrar abono
   v1.2», «Modelo conceptual v1.1».
2. **La versión del producto es un manifiesto/baseline**: `Producto Óptica v1.4.0` = lista de
   qué versión de cada artefacto aplica (y a qué versión de frontend/backend/BD corresponde).
3. Si cambias sólo JavaFX, se sube la versión del producto si corresponde una entrega, y se
   actualizan **sólo los artefactos afectados**; los demás se **heredan** en el manifiesto
   (marca «vigente desde vX», no hay que renumerarlos ni rehacerlos).
4. Un cambio «puntual» no obliga a redibujar todo: el baseline dice qué cambió y qué se
   conserva. Lo que nunca debe pasar es que el manifiesto apunte a una versión vieja sin
   decirlo.

**Estado**: no implementado (no hay campo de versión de artefacto ni manifiesto de release
en DMS). Es decisión abierta para G8. Lo que propongo: versionado por artefacto + manifiesto
de producto, no una versión global que se reinicia con cada cambio.

## 6. Cobertura: sólo semáforo, no bloqueo

- Fila: `tipo: existentes / esperados`; estados: listo, faltante, opcional.
- Obligatoriedad **no bloqueante**: el estándar recomienda y avisa; DMS sigue abriendo y
  exportando cualquier cosa. La disciplina es de Marcos (empresa), no del programa.
- No se agregan interacciones ni se simula nada en Wireframes.

## 7. Backlog de implementación (DMS)

| Id | Qué | Depende de | Estado |
|---|---|---|---|
| G1 | Modelo de Perfil documental del producto (interno) + plantillas por producto | — | PENDIENTE |
| G2 | Inventario de unidades esperadas: se propone desde el Levantamiento lógico y es editable a mano | G1 | PENDIENTE |
| G3 | Panel «Cobertura» con semáforo existente/esperado y faltantes (sólo informativo) | G1,G2 | PENDIENTE |
| G4 | Avisos no bloqueantes al validar/exportar | G3 | PENDIENTE |
| G5 | Derivación ampliada: borradores Markdown con IDs/nombres desde el levantamiento para los tipos que hoy no derivan | G2 | PENDIENTE |
| G6 | Cobertura de pantallas: flujo de pantallas vs pantallas dibujadas en Wireframe | G2 | PENDIENTE |
| G7 | Guía académica: mantener 1 lámina por tipo; no inflar ejemplos | — | DECIDIDO (sí) |
| G8 | Versión por artefacto + manifiesto/baseline del producto | G1 | PENDIENTE (propuesta de §5) |

### Brecha actual confirmada

- `DiagramCardinality` sólo se usa para agrupar pestañas (`EditorTabCollections`); no cuenta
  ni valida.
- Derivación desde levantamiento lógico: 9 destinos. **Faltan** `uml-sequence`,
  `uml-activity`, `uml-state`, `uml-class`, `c4-context`, `c4-containers`,
  `technical-deployment`.
- La importación de Óptica trae 1 secuencia (abono) porque el set de Markdown sólo traía una;
  DMS la acepta sin avisar.
- **Transferencia a Óptica**: cuando los diagramas de Óptica estén validados, su contexto
  documental en formato DMS (carpeta `docs/dms`) debe subirse al repo de Óptica (MMDevCo) y
  no perderse. **No borrar la carpeta de trabajo**; hoy no se sube porque aún está en pulido.
- Deuda de tests: 21 fallas preexistentes, entre ellas el importador de código Python
  (Python 3.13 / backend local). Aparte del estándar; no bloquean este frente.

## 8. Decisiones tomadas (2026-12-29) y preguntas abiertas

Cerradas por Marcos:

1. Es documentación **interna por producto**; no hay entrega a cliente. (Adiós «Perfil de
   entrega».)
2. **No hay filas que bloqueen**; DMS abre lo que sea; la cobertura es informativa.
3. El inventario se propone desde el **Levantamiento lógico**, y se puede ajustar a mano en
   DMS (sin otra entrevista).
4. **Wireframe** = un documento por módulo con todas las pantallas, maqueta estática;
   validar contra flujo de pantallas.
5. **G5** = borradores de los tipos que faltan (secuencia, actividad, estados, clases, C4,
   despliegue) a partir del levantamiento; no infraestructura nueva.
6. Guía académica: **1 lámina/ejemplo por tema**; ejemplos extra en recursos IA/proyecto.
7. Subir `docs/dms` al repo de Óptica **cuando todo esté bueno**; no perder el contexto.

Preguntas abiertas:

- **Versiones** (§5): ¿aceptas «versión por artefacto + manifiesto de producto» o prefieres
  una versión única global de producto que cambie con cualquier edición? Propuesta: la
  primera.
- ¿Las anotaciones de «recomendado» (no bloqueante) viven sólo en la bitácora/plan o
  también como dato editable en DMS? Propuesta: dato editable del perfil del producto.
- G5: ¿borrador **completo** con nodos/conectores deducidos (cuando se pueda) o **esqueleto**
  mínimo con título/IDs y tú lo llenas? Propuesta: lo máximo deducible + editable.
