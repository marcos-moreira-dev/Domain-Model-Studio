# Tanda 026 — UML Secuencia: sanitizar offsets legacy que colapsan filas

## Problema corregido

En algunos diagramas UML Secuencia importados, las flechas horizontales quedaban visualmente apiladas en una misma franja aunque el orden temporal del Markdown fuera correcto.

La causa probable era que el canvas común persistía `labelOffsetY` en los conectores. En UML Secuencia ese offset se estaba reutilizando como desplazamiento de toda la fila temporal, de modo que offsets heredados podían cancelar el autoespaciado profesional.

## Decisión

La posición vertical base de cada mensaje se mantiene por orden temporal. Si los offsets existentes producen filas con menos de 50 px de separación, se consideran legacy/contaminados y se ignoran para el render automático.

## Resultado esperado

Al abrir o reimportar una secuencia, cada mensaje debe recuperar filas temporales separadas. Las etiquetas viajan con su flecha porque ambas se calculan desde la misma `messageY`.
