# Contrato de uso de Recursos IA — Domain Model Studio

Estado: recurso de referencia, no importable como proyecto.
Uso: copiar junto con una gramática específica cuando se pida a una IA generar Markdown para Domain Model Studio.

## Regla principal

La IA no decide qué es importable. Domain Model Studio importa únicamente Markdown con `diagram_type` válido, front matter correcto y cuerpo compatible con el parser activo del tipo.

## Flujo recomendado

1. Elegir un tipo de diagrama/documento.
2. Leer la gramática oficial del tipo.
3. Usar una plantilla o ejemplo del mismo `diagram_type`.
4. Pedir a la IA Markdown importable, sin explicaciones mezcladas dentro del archivo.
5. Importar en la aplicación.
6. Validar visualmente, corregir, guardar `.dms` y exportar.

## No hacer

- No importar este contrato como proyecto.
- No mezclar gramática de un tipo con plantilla de otro.
- No convertir notas, advertencias o alternativas narrativas en nodos falsos.
- No tratar un ejemplo como garantía de corrección del dominio del cliente.
- No cambiar `diagram_type` por nombres visibles traducidos.

## Señales de Markdown compatible

- Empieza con front matter `---` cuando es archivo importable.
- Declara `dms_version`, `diagram_type`, `name`, `status` e `importable` cuando corresponda.
- Usa secciones reconocibles por el tipo.
- Conserva IDs estables cuando el tipo trabaja con relaciones, módulos, entidades o fragmentos.
- Se puede revisar humanamente sin depender de conversación previa con la IA.
