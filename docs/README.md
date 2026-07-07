# Documentación de Domain Model Studio

Esta carpeta contiene documentación viva del producto. Desde la consolidación documental del 5 de julio de 2026, toda documentación cuyo eje sea una tanda o un plan de tandas se centraliza exclusivamente en `docs/tandas/`; las demás subcarpetas conservan documentación temática vigente. La documentación histórica sin valor operativo no se conserva por inercia.

## Lectura recomendada

1. `README.md` en la raíz: descripción pública del producto, flujo de trabajo y ejecución básica.
2. `scripts/README.md`: scripts vigentes para validar, ejecutar y empaquetar.
3. `docs/documentacion/MAPA_DOCUMENTACION_VIVA.md`: mapa corto de documentos que mandan.
4. `docs/documentacion/POLITICA_DOCUMENTAL_REPOSITORIO.md`: regla de conservación/eliminación documental.
5. `docs/tandas/README.md`: índice maestro y regla canónica de documentación por tandas.
6. `docs/desarrollo/refactor/PLAN_REFACTOR_SOLID.md`: plan de refactor integral con criterio de no tocar si no aporta valor.
7. `docs/producto/MATRIZ_CAPACIDADES_REALES.md`: capacidades reales del producto.
8. `docs/testeo/MATRIZ_CASOS_USO_Y_TESTS.md`: trazabilidad de casos de uso y pruebas.
9. `docs/tecnico/CONTRATO_IMPORTACION_MARKDOWN.md`: contrato general de importación Markdown.
10. `docs/tecnico/CONTRATO_MARKDOWN_LEVANTAMIENTO_LOGICO.md`: contrato canónico del Levantamiento lógico.
11. `docs/ia/RECURSOS_IA.md`: recursos exportables para trabajar con IA.

## Regla vigente

- Se conserva Markdown si explica una capacidad actual, una frontera arquitectónica, una guía operativa, un contrato técnico, una matriz de pruebas o una decisión todavía vigente.
- Las tandas se documentan únicamente en `docs/tandas/`; no se crean nuevos Markdown de tanda en otras familias.
- Se elimina Markdown si solo registra una etapa pasada, una hipótesis abandonada, un smoke sustituido o una bitácora ya absorbida por documentación viva.
- No se archiva por defecto. El histórico solo se conserva si tiene valor concreto de auditoría, compatibilidad o diagnóstico.

## Estado post Tanda 27

La limpieza documental dejó el repositorio orientado a producto y refactor: menos bitácora, menos scripts, menos planes viejos y más foco en documentación que ayuda a ejecutar, validar, usar o extender la aplicación.


## Motor código → UML Clases

Estado vivo: `sourcecode/ESTADO_MOTOR_CODIGO_UML.md`  
Smoke focal: `sourcecode/SMOKE_RELEASE_MOTOR_CODIGO_UML.md`

Las bitácoras retiradas de la superficie viva se conservan fuera de `docs/`, bajo `historical-docs/`, y no son fuente de verdad vigente.
