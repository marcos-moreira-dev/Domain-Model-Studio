# Tanda 023 — Catálogo de compatibilidad desacoplado, persistencia y actualización segura

## Objetivo

Convertir la semilla estática de compatibilidad en un subsistema versionado y auditable sin mezclar reglas con parsers ni con la interfaz. El catálogo activo puede persistirse, verificarse y reemplazarse de forma segura; la semilla embebida queda como último fallback conservador.

## Arquitectura

### Application

- `CompatibilityCatalogRepositoryPort`: puerto de carga y sustitución.
- `LoadSourceCompatibilityCatalogUseCase`: obtiene la fotografía activa con origen y warnings.
- `UpdateSourceCompatibilityCatalogUseCase`: valida el candidato y aplica política anti-downgrade antes de delegar persistencia.
- `CompatibilityCatalogValidator`: rechaza catálogos vacíos, ids/revisiones no explícitos, ids duplicados, reglas semánticamente duplicadas y autorrelaciones.
- `CompatibilityCatalogUpdatePolicy`: exige el mismo canal (`metadata.id`) y evita retroceder silenciosamente la fecha de verificación.
- Resultados explícitos de carga y actualización con `ACTIVE_PERSISTED`, `BACKUP_RECOVERY`, `EMBEDDED_FALLBACK`, `UPDATED`, `UNCHANGED` y `REJECTED`.

### Infrastructure

- `CompatibilityCatalogJsonCodec`: snapshot JSON autocontenido con `schemaVersion = 1`.
- `FileSystemCompatibilityCatalogRepository`: snapshot activo, backup, staging, lock de proceso, SHA-256 y activación atómica.
- `CompatibilityCatalogDigest`: fingerprint SHA-256.
- `CompatibilityCatalogStoragePaths`: ubicación local estable bajo `~/.domain-model-studio/compatibility`.

### Bootstrap

`ApplicationServicesFactory` crea el repositorio persistente y expone:

- `LoadSourceCompatibilityCatalogUseCase`
- `UpdateSourceCompatibilityCatalogUseCase`

mediante `ImportApplicationServices`. La Tanda 024 podrá consumirlos para perfiles, overrides y avisos accionables sin instanciar infraestructura desde presentación.

## Formato persistido

El snapshot contiene:

- `schemaVersion`
- metadata (`id`, `revision`, `verifiedOn`, `description`)
- reglas completas
- tecnologías autocontenidas (`id`, nombre, kind, lenguaje)
- rangos con mínimos/máximos e inclusividad

Un schema desconocido se rechaza; no se intenta migrar silenciosamente.

## Flujo de actualización segura

1. Validación estructural en application.
2. Carga del catálogo actual.
3. Política de canal y anti-downgrade.
4. Codificación canónica JSON.
5. Cálculo SHA-256.
6. Comparación con checksum esperado cuando se suministra.
7. Lock exclusivo de proceso.
8. Escritura del candidato a staging y `force(true)`.
9. Relectura, decode y revalidación del staging.
10. Backup del activo anterior válido mediante staging propio.
11. Sustitución atómica del activo; fallback no-atómico solo cuando el filesystem no soporta `ATOMIC_MOVE`.
12. Relectura y verificación posterior del activo.
13. Intento de rollback desde backup ante verificación posterior inconsistente.

Nunca se activa un candidato inválido. Un checksum incorrecto, downgrade, colisión de revisión o error de I/O conserva el catálogo efectivo anterior.

## Recuperación

Orden de carga:

1. snapshot activo válido;
2. backup válido;
3. semilla embebida válida.

La recuperación queda reflejada en `CompatibilityCatalogLoadSource` y warnings internos. No se publica información pasiva en la barra de estado. La UI futura solo debe elevar problemas realmente accionables: corrupción, incompatibilidad, ambigüedad relevante o análisis degradado.

## Colisiones y downgrade

- mismo `metadata.id`: requerido para actualizar el canal activo;
- fecha `verifiedOn` anterior a la activa: rechazada;
- pérdida de fecha verificada cuando el activo sí la tiene: rechazada;
- misma `revision` con bytes/contenido diferentes: rechazada;
- mismo contenido SHA-256: `UNCHANGED`.

Las revisiones son identificadores opacos; no se comparan lexicográficamente como si fueran semver.

## Tests añadidos

- `CompatibilityCatalogValidatorTest`
- `CompatibilityCatalogUpdatePolicyTest`
- `UpdateSourceCompatibilityCatalogUseCaseTest`
- `CompatibilityCatalogJsonCodecTest`
- `FileSystemCompatibilityCatalogRepositoryTest`
- `Tanda023CompatibilityCatalogWiringSourceTest`

Cobertura principal:

- round-trip JSON;
- schema desconocido;
- ids duplicados;
- autorrelaciones;
- canal distinto;
- downgrade temporal;
- bloqueo antes del repositorio;
- fallback embebido;
- persistencia activa;
- checksum incorrecto;
- backup del activo anterior;
- recuperación con activo corrupto;
- colisión de revisión;
- wiring real del bootstrap.

## Validación local ejecutada

- compilación con `javac --release 21` del subsistema completo `application/sourcecode + infrastructure/sourcecode`;
- compilación del wiring `ImportApplicationServices + ApplicationServicesFactory`;
- compilación focalizada de los tests nuevos contra contratos JUnit mínimos;
- harness funcional de 19 checks para carga, update, SHA-256, downgrade, backup, recovery y colisiones;
- auditoría de tamaños: todos los archivos nuevos de producción quedan por debajo de 450 líneas.

No se afirma `mvn test` completo en el entorno local porque Maven no está instalado. La ejecución Windows del usuario sigue siendo la validación integral de Surefire.

## Fuera de alcance deliberado

- interfaz visual de perfiles y overrides: Tanda 024;
- descarga remota automática del catálogo: no se introduce sin un modelo explícito de confianza/autenticidad;
- migraciones automáticas entre schemas desconocidos: se rechazan;
- refactorización global de monolitos preexistentes: cierre final posterior a las tandas funcionales;
- regresión de lienzo en blanco: Tanda 033.
