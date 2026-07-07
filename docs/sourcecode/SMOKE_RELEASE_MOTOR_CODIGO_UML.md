# Smoke release del motor código → UML Clases

Estado inicial: **No aprobado automaticamente**.

Objetivo: verificar de forma focal que el motor Java + TypeScript + Python conserva sus contratos antes de preparar un release candidate.

## Ejecución

```bat
scripts\17-smoke-motor-codigo-uml.bat
```

El script ejecuta:

1. verificación estática de corpus, snapshots, worker Python y documentación viva;
2. regresiones focales de integración HTTP Python, corpus de compatibilidad, caché multilenguaje, cierre de regresiones históricas y reproducibilidad.

## Criterios de aprobación

- el contrato estático termina con código 0;
- las regresiones focales terminan con código 0;
- la suite completa `scripts\02-ejecutar-tests.bat` también está verde;
- no existen fallos de arquitectura pendientes;
- los smokes manuales del RC siguen su propia guía.

## Evidencias

- `src/test/resources/source-import-corpus/compatibility-parity-v1/MATRIX.md`
- `src/test/resources/source-import-corpus/golden-snapshots-v2/expected/`
- `docs/sourcecode/ESTADO_MOTOR_CODIGO_UML.md`
- `docs/testeo/reportes/REPORTE_SMOKE_FINAL_RC_LOCAL.md`

## Regla de seguridad

Un smoke focal exitoso **no aprueba automáticamente** el MSI ni el release candidate. Cualquier fallo de suite completa, arquitectura o smoke manual mantiene el release bloqueado.
