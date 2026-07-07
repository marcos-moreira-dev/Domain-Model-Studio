---
dms_version: "1"
diagram_type: "c4-containers"
name: "Plantilla — C4 Contenedores"
sample_kind: "template"
domain: "general"
status: "importable"
importable: true
intended_output: "diagrama visual"
---
# C4 Contenedores

> Plantilla importable para generar el diagrama visual y ajustar la entrega.
> Salida esperada: diagrama visual.

# Contenedores

- Aplicación web: interfaz de usuario.
- API backend: reglas y servicios del sistema.
- Base de datos: información persistente.
- Worker de reportes: proceso desplegable independiente para trabajos pesados, si realmente existe.

# Relaciones

- Aplicación web -> API backend: solicitudes HTTP
- API backend -> Base de datos: lectura y escritura
- API backend -> Worker de reportes: solicita documentos bajo demanda

# Notas de alcance

- Si los reportes se generan dentro del backend, no crees un contenedor aparte; documenta esa responsabilidad en la API backend.
- Docker Compose, VPS, red, puertos y backups van en Despliegue técnico.
