# Tanda 050 — Limpieza final, documentación viva y smoke release

## Objetivo

Cerrar la fase de estabilización 038–050 sin convertir las bitácoras históricas en fuente de verdad operativa.

## Cambios

- superficie `docs/` reducida y separada de `historical-docs/`;
- estado vivo único del motor código → UML;
- smoke focal versionado para Java, TypeScript y Python;
- contrato estático de corpus, snapshots y worker;
- integración del smoke focal en la revalidación local completa;
- checklist RC actualizado con evidencia del motor;
- correcciones menores de contratos fuente desfasados tras los refactors 042–049;
- redacción determinista de rutas privadas también cuando el mapper usa macros como `${USER_HOME}`.

## Política de cierre

La Tanda 050 no declara verde un repositorio con deudas históricas de canvas o arquitectura. Esas deudas deben aparecer como bloqueos reales de RC hasta corregirse; no se rebajan umbrales ni se autoaprueban reportes.

## Evidencia

- `scripts\17-smoke-motor-codigo-uml.bat`
- `scripts\internal\verify-sourcecode-release-contract.bat`
- `docs/sourcecode/ESTADO_MOTOR_CODIGO_UML.md`
- `docs/sourcecode/SMOKE_RELEASE_MOTOR_CODIGO_UML.md`
