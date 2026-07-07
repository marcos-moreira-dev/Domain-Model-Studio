---
dms_version: "1"
diagram_type: "uml-use-case"
name: "UML Casos de uso — restaurante mínimo"
sample_kind: "minimal"
domain: "restaurante"
status: "importable"
importable: true
intended_output: "diagrama visual"
---
# Límite del sistema

- sistema: Sistema de restaurante

# Actores

- actor: Mesero
- actor: Cajero
- actor: Administrador

# Casos de uso

- caso de uso: Registrar pedido
- caso de uso: Cobrar cuenta
- caso de uso: Revisar ventas del día
- caso de uso: Ajustar inventario

# Relaciones

- Mesero -> Registrar pedido
- Cajero -> Cobrar cuenta
- Administrador -> Revisar ventas del día
- Administrador -> Ajustar inventario
