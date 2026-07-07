# Tanda 060 — Refresco incremental por archivos modificados

El refresco manual de la Tanda 059 mantiene ahora un manifiesto efímero por archivo y reutilización selectiva cuando el backend declara que puede analizar archivos aislados sin perder su contrato semántico.

## Contrato

- Cada corrida real produce un `SourceWorkspaceManifest` con identidad de raíz, ruta relativa, lenguaje, tamaño y SHA-256 de contenido.
- El diff físico distingue archivos agregados, modificados, eliminados e intactos.
- El manifiesto vive dentro del `SourceCodeParseOutcome` residente en la sesión efímera; no crea una base persistente del repositorio.
- Los backends conservadores siguen usando caché por partición completa.
- Los backends que declaran `FILE` reutilizan fragmentos por archivo:
  - archivo intacto → hit y reutilización;
  - archivo modificado → solo ese fragmento se recalcula;
  - archivo nuevo → se analiza y almacena;
  - archivo eliminado → su entrada fina se poda al observar el nuevo conjunto.
- Después de combinar fragmentos, la normalización global sigue ejecutándose para reconstruir resolución y relaciones transversales.
- El diff UML y la preservación de layout de la Tanda 059 permanecen como última etapa del refresco.
- Un backend que necesita contexto de proyecto no se fuerza a modo por archivo: usa `PARTITION` como fallback seguro.

## Integración

- `SourceWorkspaceManifestPort` mantiene `Files` y `MessageDigest` fuera de aplicación.
- `Sha256SourceWorkspaceManifestFactory` implementa el fingerprint real.
- `SourceCodeParserPort.incrementalParsingScope()` declara la granularidad segura.
- `InMemorySourceCodeIncrementalParseCache` conserva LRU acotado y añade composición selectiva por archivo.
- `RefreshSourceRepositoryFromCodeUseCase` entrega `SourceWorkspaceChangeSet` junto al diff semántico.

La caché continúa siendo efímera y acotada. El manifiesto reproducible de la Tanda 049 sigue teniendo otra responsabilidad: identidad auditable de una corrida completa; no se duplica ni se sustituye.
