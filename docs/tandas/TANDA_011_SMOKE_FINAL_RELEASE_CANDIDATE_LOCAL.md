# Tanda 011 — Smoke final y release candidate local

## Propósito

Cerrar la alineación profesional con un contrato verificable de **smoke final + release candidate local**. Esta tanda no declara el producto aprobado; deja el flujo listo para ejecutar en Windows con evidencia automatizada, reportes humanos y bloqueo explícito de aprobación automática.

## Cambios

- Se agregó un checklist vivo en `application/release` para centralizar etapas, comandos y evidencias del RC local.
- Se agregó `scripts\internal\verify-final-smoke-docs.bat`.
- `scripts\13-revalidacion-local-completa.bat` verifica también los documentos de smoke final.
- `scripts\16-release-candidate.bat` verifica los documentos de smoke final antes de preparar el manifiesto RC.
- Se agregó guía final: `docs\testeo\SMOKE_FINAL_RC_LOCAL.md`.
- Se agregó reporte final seguro: `docs\testeo\reportes\REPORTE_SMOKE_FINAL_RC_LOCAL.md`.

## Criterios protegidos

- Ningún reporte manual debe aprobarse automáticamente.
- Los reportes arrancan en `Pendiente` o `No aprobado`.
- El RC local exige tests, smoke render, app-image, MSI, manifiestos y reportes humanos.
- Las limitaciones conocidas siguen siendo parte del criterio de cierre.

## Pruebas sugeridas

```bat
mvn -Dtest=ReleaseCandidateReadinessChecklistTest test
mvn -Dtest=Tanda011ReleaseCandidateFinalSourceTest test
mvn test
scripts\13-revalidacion-local-completa.bat
scripts\16-release-candidate.bat
```

## Resultado esperado

El flujo puede preparar un paquete RC local verificable, pero la aprobación final sigue dependiendo del smoke humano documentado en:

- `docs\testeo\reportes\REPORTE_SMOKE_FINAL_RC_LOCAL.md`
- `docs\testeo\reportes\REPORTE_INSTALABLE_WINDOWS_RC.md`
