---
dms_version: "1"
diagram_type: "uml-state"
name: "Plantilla — UML Estados"
sample_kind: "template"
domain: "general"
status: "importable"
importable: true
intended_output: "diagrama visual"
---
# UML Estados

> Plantilla oficial importable: usa punto inicial, estados estables, transiciones etiquetadas y estados finales cuando el ciclo puede cerrarse.

# Estado inicial

- estado inicial: Inicio

# Estados

- estado: borrador
- estado: pendiente
- estado: aprobada
- estado: rechazada

# Estados finales

- estado final: cerrada

# Transiciones

- Inicio -> borrador: crear
- borrador -> pendiente: enviar
- pendiente -> aprobada: aprobar [datos válidos] / reservar cupo
- pendiente -> rechazada: rechazar [datos inválidos]
- aprobada -> cerrada: cerrar
