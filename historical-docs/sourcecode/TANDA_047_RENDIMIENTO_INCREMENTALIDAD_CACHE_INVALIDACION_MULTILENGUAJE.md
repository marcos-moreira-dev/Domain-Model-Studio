# Tanda 047 — Rendimiento, incrementalidad, caché e invalidación multi-lenguaje

## Objetivo

Reducir el coste de volver a analizar un proyecto fuente sin mezclar esta optimización con el estado visual ni con una futura sesión persistente del repositorio.

La unidad de reutilización es una **partición de parsing**:

```text
source root + lenguaje + versión solicitada + backend efectivo + perfil de compatibilidad + contenido de archivos
```

El modelo neutral global **no se cachea**. Después de combinar particiones reutilizadas y recalculadas siempre se ejecuta `ParsedCodeProjectNormalizer`, de modo que las relaciones internas y cross-stack se vuelvan a resolver con el estado completo más reciente.

## Arquitectura

### Contrato de aplicación

`SourceCodeIncrementalParseCachePort` desacopla el caso de uso del mecanismo concreto de caché.

```text
SourceCodeProjectParserUseCase
        ↓
selección de parser/backend
        ↓
SourceCodeParseRequest
        ↓
SourceCodeIncrementalParseCachePort.getOrCompute(...)
        ↓
partial ParsedCodeProject
        ↓
merge de todas las particiones
        ↓
ParsedCodeProjectNormalizer
```

El contrato deshabilitado conserva la compatibilidad de constructores y tests existentes.

### Implementación de infraestructura

`InMemorySourceCodeIncrementalParseCache`:

- efímero: vive solo durante la JVM;
- acotado: LRU con 96 entradas por defecto;
- presupuesto adicional de 250 000 items de modelo retenidos;
- una partición individual que excede el presupuesto entra en bypass y no se cachea;
- thread-safe en acceso y mutaciones;
- no persiste código ni modelos en disco;
- permite `invalidateSourceRoot(...)` y `clear()`;
- expone métricas acumuladas de hits, misses, stores, evictions, bypasses e items retenidos.

### Fingerprint

`Sha256SourceCodeFingerprint` usa SHA-256 sobre:

- rutas relativas ordenadas;
- lenguaje del archivo;
- tamaño;
- contenido binario real;
- identidad y ubicación de la raíz;
- versión solicitada;
- backend y capacidad efectiva;
- perfil de compatibilidad.

No se confía únicamente en `mtime`, por lo que un archivo con timestamp conservado pero contenido distinto invalida la partición.

Si un archivo no es legible, el caché entra en **bypass seguro** y ejecuta el parser sin almacenar el resultado.

## Invalidación selectiva

Ejemplo con una raíz mixta:

```text
workspace
├─ Java
├─ TypeScript
└─ Python
```

Primera pasada:

```text
Java       MISS → parse → store
TypeScript MISS → parse → store
Python     MISS → parse → store
```

Segunda pasada sin cambios:

```text
Java       HIT
TypeScript HIT
Python     HIT
```

Si cambia solo un `.java`:

```text
Java       MISS → parse → store nueva huella
TypeScript HIT
Python     HIT
```

Después, la normalización global vuelve a ejecutarse para evitar relaciones cross-language obsoletas.

## Wiring

`ApplicationServicesFactory` instala `InMemorySourceCodeIncrementalParseCache` en el `SourceCodeProjectParserUseCase` productivo.

Los constructores históricos del caso de uso conservan comportamiento compatible mediante un caché deshabilitado.

## Validación de la tanda

Se añadieron pruebas para:

- reutilización de Java + TypeScript + Python sin cambios;
- invalidación exclusiva del lenguaje modificado;
- preservación del modelo combinado;
- LRU y evicción;
- invalidación explícita por source root;
- limpieza total;
- contrato de wiring en bootstrap;
- orden correcto: caché parcial antes de normalización global.

Además se ejecutó un probe real sobre el corpus full-stack Java + TypeScript + Python:

```text
primera pasada: parsers reales
segunda pasada: 3 hits, 0 reparses de particiones
cambio solo TypeScript: 2 hits + 1 miss
```

En la máquina de validación de esta tanda, la segunda pasada del corpus real pasó aproximadamente de ~2 s a ~27 ms. Esta cifra es evidencia local, no un SLA del producto.

## Límites deliberados

Esta tanda no implementa todavía:

- sesión de repositorio vinculada a pestaña;
- botón manual de refresco;
- manifiesto persistente o temporal del workspace;
- detección de archivos cambiados sin escaneo;
- cache persistente entre reinicios.

Esas responsabilidades quedan para las tandas 058–060. La 047 deja la infraestructura de reutilización por partición lista para ser consumida por ellas.
