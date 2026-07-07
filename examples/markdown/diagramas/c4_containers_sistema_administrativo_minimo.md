---
dms_version: "1"
diagram_type: "c4-containers"
name: "C4 Contenedores — sistema administrativo mínimo"
sample_kind: "minimal"
domain: "sistema administrativo"
status: "importable"
importable: true
intended_output: "diagrama visual"
---
# Contenedores

- Aplicación de escritorio: operación diaria del negocio.
- API backend: reglas, validaciones, seguridad y servicios de aplicación.
- Base de datos PostgreSQL: datos persistentes.

# Relaciones

- Aplicación de escritorio -> API backend: solicitudes autenticadas.
- API backend -> Base de datos PostgreSQL: lectura y escritura.

# Notas de alcance

- La generación de PDF se considera responsabilidad interna del backend mientras no sea un proceso o servicio desplegable independiente.
- Docker, Docker Compose, servidores, puertos y redes pertenecen al diagrama de despliegue técnico, no a C4 Contenedores.
