# Tanda 015 — UX correctiva: casos de uso y modelo conceptual

## Objetivo

Cerrar dos observaciones detectadas durante prueba visual manual:

1. En UML Casos de uso, al cambiar color de un caso de uso seleccionado no debe quedar un rectángulo persistente como si fuera parte de la figura.
2. En Modelo conceptual Chen/Crow's Foot, las figuras deben calcular un tamaño mínimo a partir de sus etiquetas para que el texto quepa dentro de rectángulos, elipses y rombos.

## Cambios implementados

### UML Casos de uso

Se ajustó `CanvasStyleApplier` para no aplicar fondo/borde de estilo al contenedor JavaFX interno de figuras primitivas (`behavior-canvas-primitive-content`).

La consecuencia esperada es:

- el color se aplica a la figura UML real, por ejemplo la elipse del caso de uso;
- la decoración/contorno auxiliar de selección sigue siendo temporal;
- al deseleccionar, el rectángulo auxiliar no debe verse como estilo persistente de la figura.

### Modelo conceptual

Se agregó `ConceptualLabelSizePolicy` para calcular tamaños legibles por etiqueta.

La política se usa en:

- `GenerateInitialChenLayoutUseCase`
  - entidades;
  - atributos;
  - relaciones;
- `GenerateInitialCrowsFootLayoutUseCase`
  - ancho de entidades según nombre y atributos internos.

## Tests agregados/reforzados

- `ConceptualLabelSizePolicyTest`
- `GenerateInitialChenLayoutUseCaseTest`
- `Tanda015ConceptualUxCorrectionsSourceTest`

## Validación local mínima sugerida

```powershell
mvn -Dtest=ConceptualLabelSizePolicyTest test
mvn -Dtest=GenerateInitialChenLayoutUseCaseTest test
mvn -Dtest=Tanda015ConceptualUxCorrectionsSourceTest test
mvn test
mvn javafx:run
```

## Smoke visual sugerido

1. Abrir UML Casos de uso.
2. Seleccionar un caso de uso.
3. Cambiar su color desde Apariencia.
4. Deseleccionar.
5. Verificar que queda la elipse coloreada, pero no un rectángulo persistente alrededor.
6. Abrir Modelo conceptual Chen.
7. Reorganizar o reimportar el modelo.
8. Verificar que nombres largos como `nombre_producto_instantanea` y relaciones largas quedan dentro de sus figuras.
