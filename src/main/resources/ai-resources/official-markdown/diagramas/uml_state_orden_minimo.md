---
dms_version: "1"
diagram_type: "uml-state"
name: "UML Estados — orden mínimo"
sample_kind: "minimal"
domain: "ventas"
status: "importable"
importable: true
intended_output: "diagrama visual"
---
# Estado inicial

- estado inicial: Inicio

# Estados

- estado: borrador
- estado: pendiente_pago
- estado: pagada

# Estados finales

- estado final: anulada
- estado final: entregada

# Transiciones

- Inicio -> borrador: crear
- borrador -> pendiente_pago: confirmar
- pendiente_pago -> pagada: registrar pago
- pendiente_pago -> anulada: cancelar
- pagada -> entregada: entregar producto
