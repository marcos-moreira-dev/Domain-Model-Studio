# Tanda 009 — Exportaciones PNG/SVG/Markdown: legibilidad documental

## Objetivo

Alinear las salidas exportadas con un contrato profesional mínimo: archivos legibles, estables para revisión humana y seguros ante tamaños extremos.

Esta tanda no cambia la semántica de los diagramas. Agrega una capa transversal para que los exportadores no escriban documentos técnicamente válidos pero pobres como entrega.

## Cambios aplicados

### Markdown

Se agregó `MarkdownExportReadabilityPolicy` y `ExportMarkdownUseCase` ahora normaliza la salida antes de escribirla.

Reglas aplicadas:

- convierte saltos Windows/macOS a `\n`;
- elimina espacios finales por línea;
- garantiza separación entre frontmatter y cuerpo;
- evita bloques de saltos excesivos;
- garantiza newline final.

También se agregó un probe ligero para detectar Markdown oficial importable de DMS.

### SVG

Se agregó `SvgExportReadabilityPolicy` y `ExportSvgUseCase` ahora valida/normaliza antes de escribir.

Contrato mínimo:

- declaración XML;
- raíz `<svg>`;
- `width`, `height` y `viewBox`;
- `<metadata>` con procedencia `generated-by=Domain Model Studio`;
- newline final estable.

Los SVG vectoriales principales ahora incluyen metadatos documentales de accesibilidad:

- `role="img"`;
- `aria-labelledby`;
- `<title id="diagram-title">`;
- `<desc id="diagram-description">`.

Se aplicó a:

- SVG especializado;
- conceptual Chen;
- Crow's Foot;
- matriz de roles y permisos.

### PNG

Se agregó `VisualExportViewportPolicy` para centralizar el cálculo del viewport raster y el límite de memoria bruta.

`CanvasPngExporter` ya no calcula geometría documental de forma ad hoc; delega:

- margen documental;
- ancho/alto final;
- viewport de snapshot;
- protección ante PNG gigantes.

## Tests nuevos o actualizados

```powershell
mvn -Dtest=MarkdownExportReadabilityPolicyTest test
mvn -Dtest=SvgExportReadabilityPolicyTest test
mvn -Dtest=VisualExportViewportPolicyTest test
mvn -Dtest=ExportSvgUseCaseTest test
mvn -Dtest=Tanda009ExportReadabilitySourceTest test
```

## Validación hecha en este entorno

No hay Maven instalado en el entorno de ejecución, por eso no se corrió `mvn test` completo.

Sí se validó:

- compilación `javac` del núcleo no-JavaFX;
- compilación focalizada de tests nuevos con stubs mínimos de JUnit;
- mini-runner local de políticas de exportación: Markdown, SVG y viewport PNG.

Resultado del mini-runner:

```text
Tanda009 mini-runner PASS
```

## Riesgo

Riesgo bajo-medio.

El único cambio potencialmente sensible es que `ExportSvgUseCase` ahora rechaza SVG sin contrato documental mínimo. Los exportadores oficiales de DMS cumplen el contrato; los tests existentes con SVG falso fueron ajustados para representar un SVG real.
