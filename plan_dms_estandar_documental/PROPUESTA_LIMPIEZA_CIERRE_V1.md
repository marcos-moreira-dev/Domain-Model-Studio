# Propuesta de limpieza de `docs/` — cierre v1

> Fecha: 2026-12-29. Criterio del usuario: dejar **qué hace DMS hoy** y aprendizajes de
> ingeniería valiosos; retirar la “lata” (cómo se construyó / tandas pasadas).
> Todo está versionado en git, así que **es recuperable**; aun así no se borra sin tu OK.

## Qué propongo BORRAR (lata clara)

| Carpeta/archivo | Archivos | Motivo |
|---|---|---|
| `docs/tandas/` | 92 | historial de tandas pasadas (cómo se construyó) |
| `docs/calidad/` | 11 | auditorías Javadoc históricas |
| `docs/implementacion/` | 1 | índice de implementación (historia) |
| `docs/diagnostico/` | 1 | auditoría de estado anterior (ya está `docs/estado/`) |
| `docs/release/RELEASE_CANDIDATE_0_0_1.md` | 1 | release candidate antiguo |
| `docs/release/LIMITACIONES_CONOCIDAS_0_0_1.md` | 1 | limitaciones antiguas (superadas) |

**Total a borrar: 107 archivos.**

## Qué propongo CONSERVAR (producto + ingeniería valiosa)

- `docs/raiz/README.md`
- `docs/user-guide/` (manual de usuario)
- `docs/producto/` (decisiones y matriz de capacidades reales)
- `docs/documentacion/` (mapa y política documental)
- `docs/ia/RECURSOS_IA.md`
- `docs/teoria/` (qué es cada tipo de diagrama)
- `docs/tecnico/` (contratos, formato `.dms`, notaciones, empaquetado, capas)
- `docs/arquitectura/` (arquitectura canónica del canvas/viewport/sidebar)
- `docs/desarrollo/` (ADRs, onboarding, guía de casos de uso, cómo agregar un tipo)
- `docs/productizacion/` (casos de uso y criterios UI/UX vigentes)
- `docs/alineacion/` (contratos de alineación vigentes)
- `docs/sourcecode/` (estado del motor de código→UML)
- `docs/estado/ESTADO_ACTUAL.md`
- `docs/release/RELEASE_NOTES.md`
- `docs/testeo/` (guías y checklists de prueba; sirven de referencia de QA)

## Qué NO toco (segunda pasada opcional)

Dentro de `docs/tecnico/` hay archivos `IMP01…IMP14` (planes de implementación) que son
“cómo se hizo”; podrían retirarse en una segunda pasada si lo confirmas, pero los dejo por
si sirven de trazabilidad técnica.

## Pregunta

¿Ejecuto el borrado de los **107 archivos** de la tabla? Responde **SÍ** y lo hago + commit;
si prefieres ajustar la lista, dime qué quitar/añadir.
