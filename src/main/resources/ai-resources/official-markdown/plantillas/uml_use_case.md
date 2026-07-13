---
dms_version: "1"
diagram_type: "uml-use-case"
name: "Plantilla — UML Casos de uso"
sample_kind: "template"
domain: "general"
status: "importable"
importable: true
intended_output: "diagrama visual"
---
# UML Casos de uso

> Plantilla oficial importable: el rectángulo de límite del sistema contiene visualmente los casos; los actores quedan afuera.

# Límite del sistema

- sistema: Sistema administrativo

# Actores

- actor: Administrador
- actor: Operador
- actor: Cliente

# Casos de uso

- caso de uso: Gestionar registros
- caso de uso: Validar permisos
- caso de uso: Consultar reportes
- caso de uso: Configurar permisos
- caso de uso: Exportar reporte

# Relaciones

- Administrador -> Configurar permisos
- Operador -> Gestionar registros
- Gestionar registros -> Validar permisos: <<include>>
- Exportar reporte -> Consultar reportes: <<extend>>
