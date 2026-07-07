---
dms_version: "1"
diagram_type: "technical-deployment"
name: "UENS — despliegue técnico escolar"
sample_kind: "uens-family"
domain: "unidad educativa"
status: "importable"
importable: true
intended_output: "diagrama visual"
description: "Despliegue técnico con ambientes, estaciones cliente, servidores, servicios, PostgreSQL, red local y almacenamiento de reportes."
---
# Ambientes

- Desarrollo local
- Piloto administrativo
- Producción escolar controlada

# Clientes y estaciones

- PC de Secretaría: ejecuta aplicación desktop y opera estudiantes, representantes, secciones, calificaciones y reportes.
- PC de Administración: ejecuta aplicación desktop con rol ADMIN para usuarios, auditoría y reportes sensibles.
- Equipo de revisión institucional: consulta reportes mediante usuario administrativo autorizado cuando la política lo permita.
- Laptop de soporte planificada: acceso controlado para diagnóstico, sin modificar datos sensibles salvo autorización.

# Servidores y nodos

- Servidor de aplicación: equipo host del backend escolar.
- Servidor PostgreSQL: equipo o servicio administrado que conserva datos académicos y administrativos.

# Servicios y procesos

- API backend Spring Boot: reglas de negocio, seguridad JWT, módulos académicos y administrativos.
- Worker de reportes: proceso interno para generación de XLSX, PDF y DOCX cuando aplique.

# Bases de datos

- Base PostgreSQL escolar: almacén principal de datos académicos y administrativos.

# Redes

- Red local institucional: conecta estaciones internas con servidor de aplicación y base de datos.

# Artefactos y almacenamiento

- Almacenamiento de reportes: guarda archivos XLSX, PDF y DOCX generados.

# Conexiones

- PC de Secretaría -> API backend Spring Boot: HTTP interno autenticado.
- PC de Administración -> API backend Spring Boot: HTTP interno autenticado.
- Equipo de revisión institucional -> API backend Spring Boot: acceso controlado para reportes.
- Laptop de soporte planificada -> API backend Spring Boot: diagnóstico autorizado.
- Servidor de aplicación -> API backend Spring Boot: aloja servicio.
- Servidor de aplicación -> Worker de reportes: aloja proceso de reportes.
- Servidor PostgreSQL -> Base PostgreSQL escolar: aloja base de datos.
- API backend Spring Boot -> Base PostgreSQL escolar: conexión privada a base de datos.
- Servidor de aplicación -> Almacenamiento de reportes: aloja almacenamiento local o volumen.
- Worker de reportes -> Almacenamiento de reportes: escritura y lectura de archivos generados.
- Red local institucional -> Servidor de aplicación: acceso interno restringido.

# Observaciones

- ENVIRONMENT y NETWORK deben comportarse como contenedores visuales, no como decoración.
- Las credenciales no deben quedar en archivos versionados.
- Los respaldos deben probarse con restauración periódica.
- La operación escolar debe considerar cortes de energía y conectividad limitada.
