# Tanda 006 — UML Casos de uso y UML Estados profesionales

## Objetivo

Alinear los diagramas UML Casos de uso y UML Estados con la teoría visual mínima esperada para una entrega profesional, sin convertir Domain Model Studio en una herramienta UML industrial completa.

## Cambios aplicados

### UML Casos de uso

- El importador Markdown agrega un `SYSTEM_BOUNDARY` por defecto cuando un Markdown importable trae actores y casos de uso, pero no declara explícitamente el límite del sistema.
- El exportador Markdown separa el documento en secciones profesionales:
  - `Límite del sistema`;
  - `Actores`;
  - `Casos de uso`;
  - `Relaciones`.
- El SVG especializado deja de representar casos de uso como tarjetas genéricas:
  - actor como monigote UML;
  - caso de uso como elipse;
  - límite del sistema como rectángulo visual de fondo;
  - asociaciones sin flecha;
  - `include` y `extend` como conectores punteados con flecha abierta.
- El validador advierte si el límite del sistema se conecta con flechas, porque en UML es contenedor visual, no participante.

### UML Estados

- El importador reconoce mejor estados iniciales, finales y terminales.
- El exportador Markdown separa:
  - `Estado inicial`;
  - `Estados`;
  - `Estados finales`;
  - `Transiciones`.
- El SVG especializado representa:
  - punto inicial sólido;
  - estado normal como caja redondeada;
  - estado final como doble círculo;
  - transición con clase SVG propia.
- El validador advierte si:
  - el estado inicial no tiene transición saliente;
  - el estado final no es alcanzable;
  - el estado final tiene transiciones salientes;
  - una transición no indica evento, guarda ni acción.

## Recursos oficiales actualizados

- Plantilla UML Casos de uso.
- Plantilla UML Estados.
- Ejemplos mínimos de restaurante y orden.
- Ejemplos UENS de casos de uso y estados.
- Gramáticas IA de UML Casos de uso y UML Estados.

## Tests nuevos

- `BehaviorUseCaseStateProfessionalMarkdownTest`
- `UmlUseCaseStateProfessionalSemanticsTest`
- `SpecializedBehaviorSvgNotationTest`
- `Tanda006UmlUseCaseStateProfessionalSourceTest`

## Validación local en este entorno

- Compilación focalizada con `javac` del código tocado.
- Compilación focalizada de tests nuevos con stubs mínimos de JUnit.
- Mini-runner local: 7 tests PASS.

## Limitación

No se ejecutó `mvn test` completo porque el entorno de trabajo no tiene Maven instalado.
