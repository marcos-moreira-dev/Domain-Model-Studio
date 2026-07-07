---
dms_version: "1"
diagram_type: "technical-deployment"
name: "Plantilla — Despliegue técnico"
sample_kind: "template"
domain: "general"
status: "importable"
importable: true
intended_output: "diagrama visual"
---
# Despliegue técnico

> Plantilla importable para generar el diagrama visual y ajustar la entrega.
> Salida esperada: diagrama visual.

# Ambientes

- Desarrollo local
- Piloto
- Producción

# Clientes y estaciones

- Equipo de usuario: ejecuta cliente, navegador o app de escritorio.

# Servidores y nodos

- Servidor de aplicación: nodo físico, virtual o administrado donde corre el backend.

# Servicios y procesos

- Servicio principal: API, backend o proceso ejecutable.

# Bases de datos

- Base de datos principal: conserva datos persistentes.

# Redes

- Red interna: comunica clientes y servicios autorizados.

# Artefactos y almacenamiento

- Paquete de despliegue: JAR, imagen, instalador o artefacto publicado.

# Conexiones

- Equipo de usuario -> Servicio principal: HTTPS o red local.
- Servidor de aplicación -> Servicio principal: aloja servicio.
- Servicio principal -> Base de datos principal: conexión privada.
- Red interna -> Servidor de aplicación: acceso restringido.
