# Worker Python v1 — fuente modular

El worker desplegado sigue siendo un único `dms-python-engine-v1.py` para preservar el lanzamiento
aislado (`python -I -S -B`) y no depender de imports del proyecto. La fuente se divide por
responsabilidad en fragmentos deterministas; `scripts/dev/compose-python-worker.py` recompone el
bundle y la prueba `Tanda042PythonWorkerBundleParityTest` exige igualdad byte a byte.

Orden de composición:
- `00_protocol.pyfrag` — líneas 1-139: Protocolo, capacidades, diagnósticos y constantes.
- `10_types.pyfrag` — líneas 140-399: Source spans, imports, type refs y targets de relación.
- `20_relations.pyfrag` — líneas 400-530: Multiplicidades y emisión de relaciones con evidencia.
- `30_members.pyfrag` — líneas 531-851: Miembros, provenance, clases y parámetros genéricos.
- `40_extraction.pyfrag` — líneas 852-1009: Recorrido de clases, aliases y builders estructurales.
- `50_runtime.pyfrag` — líneas 1010-1139: Parsing versionado, límites de raíz, analyze y main.
