# Tanda 002 — UML Secuencia: importación profesional de alternativas y retornos

## Objetivo

Cerrar la primera corrección funcional de UML Secuencia después de la auditoría profesional. La tanda se concentra en el punto que más podía deformar la teoría del diagrama: importar excepciones/alternativas como si fueran participantes y permitir que la secuencia invente mensajes implícitos.

## Alcance aplicado

- Se ajustó `BehaviorMarkdownParser` para que, en `uml-sequence`, las secciones `Alternativas`, `Excepciones`, `Camino alterno` y `Flujo alterno` se procesen antes que las notas genéricas.
- Las alternativas de una secuencia ya no se importan como lifelines falsas.
- Varias alternativas se agrupan en un único fragmento combinado `alt` con operandos.
- Una sola excepción/alternativa se importa como fragmento `opt` con guarda.
- El fragmento generado incluye rango temporal cuando existen mensajes reales.
- Se agregó soporte para flecha inversa `<-` en Markdown de secuencia.
- En `uml-sequence`, la flecha inversa crea una relación `RETURN_MESSAGE` desde el participante de la derecha hacia el de la izquierda.
- Se bloqueó la creación de mensajes implícitos en UML Secuencia cuando solo existen participantes.

## Decisión teórica

En UML Secuencia, una condición de error o alternativa no es un objeto vivo. Debe representarse como fragmento combinado:

```txt
alt [credenciales inválidas]
else [sesión no persistida]
end
```

En la gramática Markdown de Domain Model Studio esto queda representado como un nodo `FRAGMENT` con operador `alt` y operandos con guardas.

Para un único caso condicionado, se usa `opt`, porque un `alt` con un solo operando queda débil desde el punto de vista UML.

## Ejemplo de entrada

```markdown
# Participantes

- Usuario
- Cliente JavaFX
- API de identidad

# Mensajes

1. Usuario -> Cliente JavaFX: abre shell autorizado
2. Cliente JavaFX -> API de identidad: devuelve token crudo una sola vez

# Alternativas

- Si el usuario no existe, está inactivo o la contraseña falla.
- Si la sesión no puede persistirse.
```

## Resultado esperado

```txt
Participantes: Usuario, Cliente JavaFX, API de identidad
Mensajes: 2
Fragmentos: 1
Tipo de fragmento: alt
Operandos: 2
Rango: 1..2
```

## Tests agregados o reforzados

- `BehaviorSequenceAlternativeSectionImportTest`
  - valida que varias alternativas generen un solo `alt` con operandos;
  - valida que `Excepciones` se procese como alternativa de secuencia antes que nota genérica.

- `BehaviorSequenceProfessionalEdgeImportTest`
  - valida que `<-` cree un retorno desde la derecha hacia la izquierda;
  - valida que una secuencia con solo participantes no invente mensajes temporales.

## Validación local realizada aquí

No hay Maven disponible en este entorno. Se validó con `javac` focalizado:

```txt
BehaviorMarkdownParser.java
SequenceTimelineLayoutPolicy.java
BehaviorSequenceAlternativeSectionImportTest.java
BehaviorSequenceProfessionalEdgeImportTest.java
```

Para la validación completa se debe correr en Windows con Maven.

## Comandos sugeridos en Windows

```powershell
mvn test
mvn -Dtest=BehaviorSequenceAlternativeSectionImportTest test
mvn -Dtest=BehaviorSequenceProfessionalEdgeImportTest test
mvn -Dtest=SequenceTimelineProfessionalSpacingTest test
mvn javafx:run
```

## Límites de la tanda

No se rediseña todavía todo el render del diagrama de secuencia.
No se cambia el formato `.dms`.
No se fuerza una nueva gramática de todos los Markdown existentes.
No se tocan C4, despliegue, casos de uso ni estados.

La intención es que los Markdown importados ya no generen diagramas engañosos antes de pasar a la siguiente tanda visual/exportable.
