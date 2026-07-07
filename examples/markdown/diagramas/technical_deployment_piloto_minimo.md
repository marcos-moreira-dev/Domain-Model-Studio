---
dms_version: "1"
diagram_type: "technical-deployment"
name: "Despliegue técnico — piloto mínimo"
sample_kind: "minimal"
domain: "piloto"
status: "importable"
importable: true
intended_output: "diagrama visual"
---
# Ambientes

- Desarrollo local
- Piloto interno

# Clientes y estaciones

- Laptop del operador: ejecuta el cliente o navegador del piloto.

# Servidores y nodos

- Servidor piloto: nodo donde corre la aplicación durante la revisión interna.

# Servicios y procesos

- Servicio web piloto: API y recursos web del sistema piloto.

# Bases de datos

- Base de datos piloto: conserva datos de prueba controlada.

# Redes

- Red interna piloto: conecta la laptop del operador con el servidor piloto.

# Conexiones

- Laptop del operador -> Servicio web piloto: HTTPS interno.
- Servidor piloto -> Servicio web piloto: aloja proceso web.
- Servidor piloto -> Base de datos piloto: aloja base de datos.
- Servicio web piloto -> Base de datos piloto: conexión privada.
- Red interna piloto -> Servidor piloto: acceso interno restringido.

# Observaciones

- El ambiente piloto no debe mezclarse con datos reales de producción.
- Las credenciales se mantienen fuera del repositorio.
