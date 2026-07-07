# Gramática IA — Despliegue técnico

Estado: gramática Markdown importable.  
Importable por la app: sí.  
Salida visual implementada: sí.  
Uso recomendado: representar dónde corre el sistema y cómo se conecta en ambientes reales o planeados.

```md
---
dms_version: "1"
diagram_type: "technical-deployment"
name: "Despliegue técnico — <sistema>"
status: "importable"
importable: true
intended_output: "diagrama visual"
---
# Ambientes

- Desarrollo local
- Piloto interno
- Producción

# Clientes y estaciones

- Equipo de usuario: ejecuta cliente, navegador o app desktop.

# Servidores y nodos

- Servidor de aplicación: nodo físico, virtual o administrado donde corre el backend.

# Servicios y procesos

- Servicio principal: API, backend, worker o proceso ejecutable.

# Bases de datos

- Base de datos PostgreSQL: conserva datos persistentes.

# Redes

- Red interna: comunica clientes y servicios autorizados.

# Artefactos y almacenamiento

- Paquete de despliegue: JAR, instalador, imagen o artefacto publicado.

# Conexiones

- Equipo de usuario -> Servicio principal: HTTPS o red local.
- Servidor de aplicación -> Servicio principal: aloja servicio.
- Servicio principal -> Base de datos PostgreSQL: conexión privada.
- Red interna -> Servidor de aplicación: acceso restringido.

# Observaciones

- Las credenciales se mantienen fuera del repositorio.
```

## Reglas profesionales

- Separar ambientes, clientes, servidores/nodos, servicios, bases de datos, redes y artefactos.
- No anidar ambientes con flechas como si `Producción` viviera dentro de `Desarrollo`; son zonas separadas.
- No usar actores humanos ni sistemas C4 como nodos de despliegue. Para eso están C4 Contexto y C4 Contenedores.
- No modelar credenciales, secretos, reglas de operación o políticas como nodos. Escríbelos en `# Observaciones`, `# Credenciales` o `# Restricciones`.
- Usar `A -> B: aloja servicio` cuando un servidor o ambiente aloja un servicio, base o artefacto.
- Usar `Servicio -> Servidor: se despliega en...` solo si quieres expresar explícitamente la dirección de despliegue.
- Etiquetar conexiones con intención o protocolo: `HTTPS`, `JDBC`, `red local`, `conexión privada`, `diagnóstico autorizado`, etc.
- Docker Compose, puertos, redes, backups y servidores sí pertenecen a Despliegue técnico, pero como nodos técnicos o notas según corresponda; no como contenedores C4.
