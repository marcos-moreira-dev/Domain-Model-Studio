# Estándar de cobertura de artefactos por producto/cliente

> Documento de trabajo del plan DMS. **Fecha: 2026-12-29.** Estado: **formalizado para implementar**.
> Depende de `PLAN.md` §6 (cardinalidad) y lo sustituye donde sea más preciso.

## 1. Qué se decidió

**Regla de alineación (principio de empresa):** todo tipo de proyecto tiene una ficha
canónica (categoría, cardinalidad, unidad de cobertura, perfil de entrega). El código
(catálogo, validaciones, layout, pestañas), la ayuda operativa del tipo activo, la guía
académica y el manual de usuario deben hablar siempre de la misma lógica. Ningún cambio
de lógica se cierra si no queda alineado en los cuatro: código + ayuda operativa + guía
académica + manual de usuario. El estándar de cobertura (Perfil de entrega) también se
documenta en el manual de usuario.

El estándar no se mide por "cuántos ejemplos tiene la guía", sino por **cuántos artefactos
del proyecto cliente se esperan** y si están todos. La guía académica explica cada tipo una
vez; los ejemplos oficiales (plantilla + mínimo + gordito) son material de referencia, no
la unidad de entrega.

Se separan dos cosas:

- **Cardinalidad del tipo**: SINGLE (un artefacto cubre el dominio) o MULTIPLE (varios
  artefactos por aspecto). Ya existe en `DiagramCardinality` y en la barra de pestañas.
- **Perfil de entrega**: el paquete concreto de artefactos que un cliente/producto debe
  tener. Incluye tipo, unidad de cobertura, regla de mínimo y obligatoriedad. **Es nuevo.**

## 2. Unidades de cobertura y mínimo esperado

| Tipo (DiagramTypeId) | Cardinalidad | Unidad de cobertura | Regla esperada |
|---|---|---|---|
| conceptual-model | SINGLE | dominio/producto | 1 modelo conceptual |
| data-dictionary | SINGLE | dominio/producto | 1 diccionario de datos |
| c4-context | SINGLE | producto | 1 por producto; obligatorio si hay sistemas externos/actores |
| c4-containers | SINGLE | producto | 1 por producto; obligatorio si hay arquitectura de software |
| technical-deployment | SINGLE | producto | 1 por producto; obligatorio si hay despliegue previsto |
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
| admin-wireframes | MULTIPLE | módulo/aplicación | **1 documento por módulo, con N pantallas dentro**; las pantallas mínimas son las del flujo de pantallas del mismo módulo |

### Corrección sobre Wireframes (2026-12-29)

El plan anterior decía "wireframes (por pantalla)". El modelo real (`WireframeDocument`)
guarda **varias `WireframeScreen` dentro de un mismo documento** (el ejemplo oficial
"ventas mínimo" trae Lista de ventas y Nueva venta). Por tanto la redacción correcta es:

- **Documento**: uno por módulo/aplicación (MULTIPLE por módulo, no por pantalla).
- **Pantallas**: son la unidad interna de cobertura. El mínimo esperado se deriva del
  inventario de pantallas del `screen-flow` del mismo módulo (y de los actores/roles).
- Lo que falta implementar: comprobar `pantallas del flujo` vs `pantallas dibujadas` y
  avisar "Falta wireframe de la pantalla X del módulo Y". Hoy no existe esa comprobación.
- `WireframeViewModel` ya permite añadir/editar varias pantallas; no se rompe nada. No
  se cambia a un archivo por pantalla (sería un cambio de formato sin necesidad).

## 3. Perfil de entrega (concepto nuevo)

Un **perfil de entrega** es una lista de filas `tipo → unidad → mínimo → obligatoriedad`
para un producto (p. ej. Óptica) o para un cliente concreto.

- Se define una vez por **producto** (plantilla) y se copia a cada **cliente**; el cliente
  puede añadir/quitar filas con justificación.
- Ejemplo orientativo para Óptica (producto de gestión de laboratorios ópticos):
  - 1 conceptual, 1 diccionario, 1 mapa de módulos, 1 roles/permisos, 1 C4 contexto,
    1 C4 contenedores, 1 despliegue, 1 levantamiento lógico, 1 grafo lógico.
  - Casos de uso: 1 por módulo (módulos: configuración, acceso, clientes, órdenes,
    inventario, ventas, compras, documentos…).
  - Secuencias: 1 por interacción crítica (p. ej. crear orden, registrar abono,
    enviar constancia, autorizar acceso).
  - Estados: 1 por entidad con ciclo de vida (Orden, Compra, Envío/Correo…).
  - Actividad/BPMN/flujo operativo: 1 por proceso (p. ej. atención de una orden).
  - Flujo de pantallas: 1 por módulo; Wireframes: 1 por módulo con tantas pantallas como
    su flujo de pantallas.
  - Clases: 1 por módulo de software.
- La obligatoriedad puede ser: **obligatoria** (bloquea entrega/exportación final),
  **recomendada** (aviso), **opcional**.

## 4. Cómo se mide la cobertura

- Una cobertura es **esperado vs existente** por fila: `tipo: existentes / esperados`.
- Requisito previo para "esperados" en tipos MULTIPLE: un **inventario de unidades**.
  - Casos de uso → módulos del mapa de módulos.
  - Secuencia → interacciones críticas (se proponen desde el levantamiento lógico /
    flujo operativo).
  - Estados → entidades con ciclo de vida (levantamiento lógico).
  - Actividad/BPMN → procesos del levantamiento lógico.
  - Flujo de pantallas → módulos.
  - Wireframes → pantallas del flujo de pantallas del módulo.
  - Clases → módulos técnicos.
- Sin inventario, la fila sólo puede decir "hay 1" (no "faltan N").

## 5. Backlog de implementación (DMS)

| Id | Qué | Depende de | Estado |
|---|---|---|---|
| G1 | Modelo de Perfil de entrega + plantillas por producto + copia a cliente | — | PENDIENTE |
| G2 | Inventario de unidades esperadas por tipo (sección/validación del levantamiento) | G1 | PENDIENTE |
| G3 | Panel «Cobertura» con semáforo existente/esperado y faltantes | G1,G2 | PENDIENTE |
| G4 | Validación/avisos al validar y exportar (obligatorio/recomendado) | G3 | PENDIENTE |
| G5 | Derivación ampliada desde levantamiento lógico a los tipos que hoy no derivan | G2 | PENDIENTE |
| G6 | Cobertura interna de Wireframes (pantallas del flujo vs pantallas dibujadas) | G2 | PENDIENTE |
| G7 | Preguntas de guía: mantener 1 lámina por tipo; no inflar ejemplos en la guía | — | RECOMENDADO |

### Brecha actual confirmada (2026-12-29)

- `DiagramCardinality` sólo se usa para agrupar pestañas (`EditorTabCollections`); no
  cuenta ni valida.
- La derivación desde levantamiento lógico tiene 9 destinos (grafo libre, grafo lógico,
  conceptual, diccionario, casos de uso, BPMN, roles, flujo de pantallas, wireframes).
  **Faltan**: uml-sequence, uml-activity, uml-state, uml-class, c4-context,
  c4-containers, technical-deployment.
- La importación de Óptica trae 1 secuencia (abono) porque el set de Markdown sólo traía
  una; DMS la acepta sin avisar. Con el perfil de entrega y G2/G3 debería avisar.
- La guía académica no necesita más ejemplos para cumplir el estándar: una lámina por
  tema es la referencia. Los ejemplos múltiples pertenecen a los recursos IA y al
  proyecto del cliente.

## 6. Preguntas estratégicas (para cerrar antes de codificar G1–G6)

1. ¿El perfil de entrega es **plantilla por producto→copia por cliente**, o se define
   directamente por cliente? (propuesta: producto + ajuste por cliente)
2. ¿Las obligatorias **bloquean** la exportación final o sólo generan aviso?
3. ¿El inventario de interacciones críticas/procesos/entidades se captura en el
   **levantamiento lógico**? (propuesta: sí; que DMS lo proponga y el usuario confirme)
4. ¿Wireframe se queda como **1 documento por módulo con N pantallas** (actual) y se valida
   contra el flujo de pantallas? (propuesta: sí)
5. ¿G5 deriva **borradores vacíos/markdown con IDs** para secuencia/actividad/estados/
   clases/C4/despliegue, o sólo crea el hueco en la cobertura?
6. ¿La guía académica mantiene **1 ejemplo por tema** y los múltiples quedan para
   recursos IA/proyecto cliente? (propuesta: sí)
