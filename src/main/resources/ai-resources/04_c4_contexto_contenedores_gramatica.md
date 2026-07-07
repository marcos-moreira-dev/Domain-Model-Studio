# Gramática IA — C4 Contexto y Contenedores

Estado: gramática Markdown importable.  
Importable por la app: sí.  
Salida visual implementada: sí, para C4 Contexto y C4 Contenedores.  
Uso recomendado: generar diagramas C4 desde una conversación con IA y corregirlos mínimamente en la app.

## C4 Contexto

```md
# C4 Contexto: <nombre del sistema>

## Sistema principal
- Nombre: <sistema>
- Propósito: <para qué existe>
- Cliente/organización: <cliente>

## Personas
### Persona: <nombre>
- Rol: <rol de negocio>
- Necesidad: <qué espera del sistema>

## Sistemas externos
### Sistema externo: <nombre>
- Propósito: <qué aporta>
- Tipo de integración: manual | API | archivo | base de datos | no aplica

## Relaciones
- <Persona/Sistema> -> <Sistema principal>: <motivo de la relación>
```

## C4 Contenedores

```md
# C4 Contenedores: <nombre del sistema>

## Contenedores
### Contenedor: <nombre>
- Tipo: desktop | web | móvil | backend/API | base de datos | almacén de archivos | servicio externo | worker/proceso desplegable
- Tecnología sugerida: <JavaFX, Spring Boot, PostgreSQL, etc.>
- Responsabilidad: <una responsabilidad principal>
- Despliegue propio: sí | no | futuro

## Relaciones
- <Contenedor A> -> <Contenedor B>: <protocolo/dato/responsabilidad>
```

## Reglas

- No mezclar C4 con diagrama de clases.
- C4 Contexto muestra el sistema desde afuera.
- C4 Contenedores muestra aplicaciones, procesos/servicios desplegables o almacenamientos principales.
- En C4, "contenedor" no significa Docker. Docker, Docker Compose, VPS, puertos, redes, backups y servidores pertenecen a Despliegue técnico.
- No crear contenedores para módulos internos, clases, librerías, JWT, filtros, controladores ni generadores PDF embebidos en el backend.
- Si reportes, PDF o autenticación viven dentro del backend, describirlos como responsabilidad/nota del backend; solo hacerlos contenedor si son worker, servicio externo o proceso desplegable separado.
- Para apps autocontenidas, indicar si backend/base de datos son locales o remotos, pero dejar los nodos físicos para Despliegue técnico.
