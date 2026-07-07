# Gramática IA — UML Estados

Estado: recurso de apoyo para IA y ejemplos oficiales.  
Importable por la app: sí.  
Editor visual implementado: sí, mediante el editor común de comportamiento.  
Uso recomendado: describir ciclos de vida de entidades, órdenes, tickets, pagos o procesos.

## Advertencia

Domain Model Studio importa y renderiza una versión básica de estados. Usar para planificación de reglas de transición.


## Estructura sugerida

```md
# UML Estados: <entidad o proceso>

## Objeto modelado
- Nombre: <entidad/proceso>
- Propósito: <por qué tiene estados>

## Estado inicial
- estado inicial: Inicio

## Estados
- estado: <nombre estable>

## Estados finales
- estado final: <nombre terminal>

## Transiciones
- <Estado A> -> <Estado B>: <evento> [condición] / <acción>
```

## Reglas

- Cada estado debe representar una condición estable y reconocible.
- Cada transición debe tener evento o condición clara.
- No usar estados para describir pantallas.

- El estado inicial debería tener una transición saliente y ningún ingreso.
- Un estado final debería ser alcanzable y no tener transiciones salientes.
