# Smoke final RC local — Domain Model Studio

## Objetivo

Esta guía agrupa el cierre humano mínimo antes de tratar un paquete como **release candidate local**. No sustituye los tests, los manifiestos ni los logs: conecta la evidencia automatizada con la revisión humana de interfaz, exportaciones, app-image y MSI.

## Orden recomendado

```bat
scripts\00-verificar-entorno.bat
scripts\02-ejecutar-tests.bat
scripts\13-revalidacion-local-completa.bat
scripts\14-app-image-completa.bat
scripts\15-msi-completo.bat
scripts\16-release-candidate.bat
```

## Evidencia automatizada esperada

- `BUILD SUCCESS` en la suite Maven.
- `target\smoke-render\SMOKE_RENDER_AUTOMATICO.md` generado.
- `target\smoke-render\contact_sheet.html` generado.
- `dist\staging\APP_IMAGE_MANIFEST.txt` con hash SHA-256.
- `dist\installer\MSI_MANIFEST.txt` con hash SHA-256.
- `dist\release\RELEASE_CANDIDATE_MANIFEST.txt` con hash SHA-256.
- `dist\release\logs\` con copia de logs.

## Smoke manual mínimo

| Área | Qué comprobar | Evidencia |
|---|---|---|
| Inicio | La app abre sin cerrar inmediatamente. | Captura o nota breve. |
| Multiproyecto | Abrir más de un proyecto, cambiar pestaña, cerrar activo y cerrar todos. | Resultado en reporte. |
| Importación Markdown | Importar ejemplos oficiales y una carpeta real pequeña. | Lista de archivos importados/omitidos. |
| UML Secuencia | Revisar separación vertical de mensajes, retornos y fragmentos `alt/opt/loop`. | PNG/SVG o nota. |
| UML Casos de uso | Confirmar límite del sistema y actores afuera. | PNG/SVG o nota. |
| C4/despliegue | Confirmar que notas no parezcan nodos y que contenedores no sean Docker por error. | PNG/SVG o nota. |
| Mapa/modelo conceptual | Revisar leyendas, dependencias y advertencias. | PNG/SVG o nota. |
| Exportaciones | Exportar Markdown, PNG y SVG donde aplique. | Rutas de salida. |
| Persistencia | Guardar `.dms`, cerrar, reabrir y verificar contenido. | Ruta del archivo. |
| Recursos IA | Exportar recursos IA y revisar mapa vivo. | Carpeta generada. |
| App-image | Abrir ejecutable de `dist\staging`. | Resultado. |
| MSI | Instalar, abrir, guardar/reabrir, desinstalar. | Resultado. |

## Criterio de decisión

No aprobar el RC si existe cualquiera de estas condiciones:

- tests fallando;
- app-image o MSI sin manifiesto;
- app instalada se cierra al abrir;
- pérdida de datos al guardar/reabrir `.dms`;
- importación Markdown oficial rota;
- SVG/PNG no exporta en diagramas principales;
- reportes manuales incompletos;
- limitaciones conocidas desactualizadas.

La decisión final se registra en `docs\testeo\reportes\REPORTE_SMOKE_FINAL_RC_LOCAL.md` y `docs\testeo\reportes\REPORTE_INSTALABLE_WINDOWS_RC.md`.
