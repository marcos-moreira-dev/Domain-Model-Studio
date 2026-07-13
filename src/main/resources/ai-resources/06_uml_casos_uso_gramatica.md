# Gramática IA — UML Casos de uso

Estado: recurso de apoyo para IA y ejemplos oficiales.  
Importable por la app: sí.  
Editor visual implementado: sí, mediante el editor común de comportamiento.  
Uso recomendado: identificar actores y funcionalidades observables del sistema.

## Advertencia

Domain Model Studio importa y renderiza una versión básica para levantamiento de requerimientos. Este formato debe respetar la teoría UML básica y no reemplaza una herramienta UML avanzada.


## Estructura sugerida

```md
# UML Casos de uso: <nombre del sistema>

## Límite del sistema
- sistema: <nombre del sistema>

> En UML tradicional, los casos de uso se dibujan dentro de un rectángulo de límite del sistema; los actores quedan fuera.

## Actores
### Actor: <nombre>
- Tipo: primario | secundario | sistema externo
- Descripción: <rol frente al sistema>

## Casos de uso
### Caso de uso: <nombre con verbo>
- Actor principal: <actor>
- Objetivo: <resultado observable>
- Precondiciones: <condiciones>
- Resultado esperado: <resultado>

## Relaciones
- <Actor> -> <Caso de uso>
- <Caso A> -> <Caso B>: <<include>>
- <Caso de extensión> -> <Caso base extendido>: <<extend>>
```

## Reglas

- Un caso de uso describe una meta del actor, no una pantalla.
- Usar `include` solo cuando un comportamiento siempre ocurre y escribirlo como `<Caso A> -> <Caso B>: <<include>>`.
- Usar `extend` solo para comportamiento opcional o condicional. La flecha parte del caso de extensión y apunta al caso base: `<Caso de extensión> -> <Caso base extendido>: <<extend>>`.
- No mezclar casos de uso con flujo detallado de pasos internos.

- El límite del sistema es contenedor visual, no actor ni nodo que reciba flechas.
