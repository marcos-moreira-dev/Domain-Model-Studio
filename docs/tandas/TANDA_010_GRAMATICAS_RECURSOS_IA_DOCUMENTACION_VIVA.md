# Tanda 010 — Gramáticas, recursos IA y documentación viva

Estado: **implementada**

## Objetivo

Alinear el paquete de Recursos IA con el contrato profesional alcanzado en las tandas 001–009: gramáticas, plantillas, ejemplos, prompts y documentación viva deben decir qué es importable, qué es solo referencia y qué debe revisarse manualmente.

## Cambios técnicos

- Se extrajo `AiResourceExportManifestBuilder` para que el índice exportado no viva mezclado dentro del exportador de classpath.
- `ClasspathAiResourceExporter` ahora genera dos documentos antes de copiar recursos:
  - `00_indice_recursos_ia.md`;
  - `01_mapa_vivo_recursos_ia.md`.
- Se agregó `AiResourceLivingDocumentationAuditService` para auditar coherencia entre:
  - `DefaultDiagramTypeDefinitions`;
  - `OfficialAiResourceDescriptors`;
  - gramáticas declaradas;
  - ejemplos mínimos;
  - ejemplos oficiales UENS;
  - aliases no exportables.
- Se agregó el recurso `00_contrato_recursos_ia.md` como referencia exportable no importable.

## Guardarraíles agregados

- Detectar IDs de recurso IA duplicados.
- Detectar archivos exportables duplicados, permitiendo aliases no exportables.
- Detectar gramáticas referenciadas por catálogo que no existen en el catálogo de recursos IA.
- Detectar ejemplos del catálogo no registrados como recursos exportables.
- Evitar que prompts o referencias se marquen como importables.
- Exigir ejemplos mínimos/completos para tipos con recursos importables.

## Resultado esperado para el usuario

Cuando el usuario exporte Recursos IA, no recibe solo una carpeta suelta de Markdown. Recibe un paquete con índice, mapa vivo por tipo de diagrama y contrato de uso. Esto reduce el riesgo de pedir a GPT un archivo con formato visualmente plausible pero no importable.

## Tests relevantes

```powershell
mvn -Dtest=AiResourceLivingDocumentationAuditServiceTest test
mvn -Dtest=ClasspathAiResourceExporterTest test
mvn -Dtest=Tanda010AiResourcesLivingDocumentationSourceTest test
mvn test
```

## Notas

Esta tanda no cambia parsers ni sintaxis de los diagramas. Su foco es mantener sincronizada la documentación operativa con el catálogo real del producto.
