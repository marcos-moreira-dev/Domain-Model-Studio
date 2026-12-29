# Estándar MMDevCo para usar DMS en sus productos + capacidades genéricas de DMS

> Documento de trabajo del plan DMS. **Fecha: 2026-12-29.** Estado: formalizado.
> **Ojo (corrección 2026-12-29):** la empresa y el producto se separan.
> - El **estándar de uso de MMDevCo** (qué tipos recomienda para SUS productos, con
>   qué unidad/mínimo) vive en la **bitácora de empresa**: `notas/INDICE-MAESTRO.md`.
> - **DMS es un producto para cualquier persona**, no sólo para Marcos. No se le ponen
>   etiquetas, perfiles ni reglas por defecto que respondan a cómo trabaja MMDevCo.
> - Si DMS ofrece «cobertura documental», debe ser una función **genérica, opcional y
>   configurable por el usuario**. Nada bloquea abrir, editar, validar ni exportar.

## 0. Regla de alineación (principio de empresa)

Cada tipo de proyecto tiene una ficha canónica (categoría, cardinalidad, unidad de
cobertura). El código (catálogo, validaciones, layout, pestañas), la ayuda operativa del
tipo activo, la guía académica y el manual de usuario deben hablar de la **misma lógica**.
Ningún cambio de lógica se cierra si no queda alineado en los cuatro: código + ayuda
operativa + guía académica + manual de usuario.

## 1. Qué se decidió (2026-12-29)

- Los diagramas de un producto de MMDevCo (Óptica, etc.) son **documentación interna
  propia**, para conocer y dirigir el producto (incluso para hablar con clientes).
  **No se entregan al cliente**. Por eso no hay «copia por cliente».
- **DMS no bloquea**: abre cualquier proyecto y no impide editar/exportar. La disciplina de
  qué tipos usar es de la empresa/usuario, no del programa.
- No se agregan etiquetas ni perfiles de MMDevCo por defecto en DMS. La recomendación de
  tipos de MMDevCo está en la bitácora, no en la interfaz.
- El estándar no se mide por «cuántos ejemplos tiene la guía», sino por cuántos artefactos
  del producto se esperan. La guía académica explica cada tipo una vez (una lámina por tema).
- El **inventario de unidades** se propone desde el **Levantamiento lógico** (documento
  estructurado con gramática propia; no es texto libre) y es **editable a mano**.
- **Versionado (aceptado):** versión por artefacto + manifiesto/baseline de producto.

## 2. Perfil documental del producto (estándar MMDevCo, en bitácora)

Lista de filas `tipo → unidad de cobertura → mínimo recomendado → prioridad` para cada
producto de MMDevCo. Es interno y es la referencia para saber si falta algo. No es una
función de DMS ni un requisito de la app.

- Ejemplo: Óptica (producto de gestión de laboratorio óptico).
- Al crear un producto nuevo se parte de una plantilla (producto) y se ajusta.
- No hay «entrega al cliente» ni aceptación. Si algún día se entrega documentación, será una
  exportación puntual, no el objetivo del estándar.
- Lo que sí podría ofrecer DMS (a cualquier usuario) es una vista opcional de **cobertura
  documental** que el propio usuario configure con sus tipos/reglas.

## 3. Unidades de cobertura y mínimo recomendado (criterio MMDevCo)

| Tipo (DiagramTypeId) | Cardinalidad | Unidad de cobertura | Regla recomendada para productos MMDevCo |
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

- Modelo real: `WireframeDocument` guarda **varias `WireframeScreen` dentro de un mismo
  documento**. Entonces **1 documento por módulo/aplicación con N pantallas dentro** (no 1
  documento por pantalla).
- **Es una maqueta estática**: se muestra en un solo workspace con sus botones, tablas y
  formularios, **sin comportamiento ni autoconfiguración**; pulsar un botón no hace nada.
- La cobertura (si existe) sólo compara «pantallas del flujo de pantallas» contra
  «pantallas dibujadas». Falta implementar (G6): avisar «falta wireframe de la pantalla X
  del módulo Y».

## 4. Inventario de unidades: de dónde sale «N esperados»

- **Fuente**: **Levantamiento lógico**, que ya es un documento estructurado según su
  gramática/estándar (la entrevista es libre, pero su contenido se formatea a secciones e
  IDs: reglas, estados, acciones, entidades candidatas, etc.). **No es texto narrativo libre.**
- **DMS lo propone automáticamente** de allí: módulos, interacciones críticas, procesos,
  entidades con ciclo de vida, pantallas por módulo, módulos técnicos.
- **Editable a mano**: se puede añadir/quitar una unidad puntual sin reescribir el
  levantamiento. Es un índice normalizado de IDs, no otro texto largo; así se controla la
  redundancia entre tipos.
- Sin inventario, una fila sólo puede decir «hay 1», no «faltan N».

Ejemplo ilustrativo: si el inventario declara 4 interacciones críticas (crear orden,
registrar abono, enviar constancia, autorizar acceso), se esperan 4 secuencias; hay 1 (la
de abono) → faltan 3. El inventario real lo confirma el usuario.

## 5. Versiones: artefacto vs producto (DECIDIDO 2026-12-29)

Se adopta el modelo estándar de configuración (baseline):

1. **Cada artefacto tiene su propia versión/revisión**: p. ej. «Secuencia Registrar abono
   v1.2», «Modelo conceptual v1.1», «Manual v3».
2. **La versión del producto es un manifiesto/baseline**: `Óptica 1.4.0` = lista de qué
   versión de cada artefacto aplica y a qué versión de frontend/backend/BD corresponde.
3. Si cambias sólo JavaFX: sube la versión del frontend o del producto si corresponde una
   entrega; se actualizan **sólo los artefactos afectados**; los demás se **heredan** en el
   manifiesto («vigente desde vX»). **No se renumeran ni se rehacen todos.**
4. Un cambio puntual no obliga a redibujar todo: el baseline dice qué cambió y qué se
   conserva; nunca puede apuntar a una versión vieja sin decirlo.

**Estado**: no implementado en DMS (no hay campo de versión de artefacto ni manifiesto de
release). Es G8. **Decisión: sí a versión por artefacto + manifiesto de producto**, no a
una versión global única que se reinicie con cada edición.

## 6. Cobertura (genérica, opcional): sólo semáforo, no bloqueo

- Si DMS la ofrece: fila `tipo: existentes / esperados`; estados: listo, faltante, opcional.
- La configuran los usuarios (perfil de MMDevCo NO va precargado).
- Obligatoriedad **no bloqueante**: DMS sigue abriendo y exportando cualquier cosa. La
  disciplina es del usuario/empresa, no del programa.
- No se agregan interacciones ni se simula nada en Wireframes.

## 7. Backlog genérico de DMS (opcional/configurable)

| Id | Qué | Depende de | Estado |
|---|---|---|---|
| G1 | Cobertura documental **opcional/configurable por el usuario** (sin perfil de empresa por defecto) | — | PENDIENTE |
| G2 | Inventario de unidades esperadas: se propone desde el Levantamiento lógico (estructurado) y es editable a mano | G1 | PENDIENTE |
| G3 | Panel «Cobertura» con semáforo existente/esperado y faltantes (sólo informativo) | G1,G2 | PENDIENTE |
| G4 | Avisos no bloqueantes al validar/exportar | G3 | PENDIENTE |
| G5 | Derivación ampliada: borradores Markdown con IDs/nombres desde el levantamiento para los tipos que hoy no derivan | G2 | PENDIENTE |
| G6 | Cobertura de pantallas: flujo de pantallas vs pantallas dibujadas en Wireframe | G2 | PENDIENTE |
| G7 | Guía académica: mantener 1 lámina por tipo; no inflar ejemplos | — | DECIDIDO (sí) |
| G8 | Versión por artefacto + manifiesto/baseline del producto | G1 | PENDIENTE; modelo DECIDIDO |

### Brecha actual confirmada

- `DiagramCardinality` sólo se usa para agrupar pestañas (`EditorTabCollections`); no cuenta
  ni valida.
- Derivación desde levantamiento lógico: 9 destinos. **Faltan** `uml-sequence`,
  `uml-activity`, `uml-state`, `uml-class`, `c4-context`, `c4-containers`,
  `technical-deployment`.
- La importación de Óptica trae 1 secuencia (abono) porque el set de Markdown sólo traía una;
  DMS la acepta sin avisar.
- **Transferencia a Óptica**: cuando los diagramas estén validados, su contexto documental
  en formato DMS (carpeta `docs/dms`) se sube al repo de Óptica (MMDevCo). **No borrar la
  carpeta de trabajo**; hoy no se sube porque aún está en pulido.
- 21 fallas preexistentes de la suite (entre ellas el importador de código Python 3.13 y
  backend): deuda aparte, no bloquean este frente.

## 8. Decisiones tomadas (2026-12-29) y preguntas abiertas

Cerradas por Marcos:

1. Documentación **interna por producto** de MMDevCo; no hay entrega a cliente.
2. **Sin bloqueos**; **sin etiquetas/perfiles de MMDevCo dentro de DMS** (la empresa no es DMS).
   La recomendación de tipos de MMDevCo vive en la bitácora.
3. Inventario propuesto desde el **Levantamiento lógico estructurado** y editable a mano.
4. **Wireframe** = un documento por módulo con todas las pantallas, maqueta estática;
   validar contra flujo de pantallas.
5. **G5** = borradores de los tipos que faltan a partir del levantamiento; no infraestructura.
6. Guía académica: **1 lámina/ejemplo por tema**; ejemplos extra en recursos IA/proyecto.
7. Subir `docs/dms` al repo de Óptica **cuando todo esté bueno**; no perder el contexto.
8. **Versiones**: versión por artefacto + manifiesto de producto (baseline).

Futuro (sólo idea, no ahora): Marcos quiere más adelante un **documento-marco / board**
de cómo manejar su empresa, que aterrice todas las capas: marketing, legal, marca,
contaduría, impuestos y atención al cliente. Se anota en la bitácora; no se implementa.

Preguntas abiertas:

- ¿La cobertura genérica se ofrece desde ya a cualquier usuario como opcional o más adelante?
- G5: ¿borrador **completo** con nodos/conectores deducidos o **esqueleto** con título/IDs?
  Propuesta: lo máximo deducible + editable.
