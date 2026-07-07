# Tanda 014 — Runtime TypeScript administrado, política de confianza y límites del proceso externo

## Objetivo

Cerrar el riesgo operativo introducido al incorporar un backend TypeScript Compiler API real mediante Node.js.

La Tanda 011 añadió un proceso externo útil y la Tanda 013 lo llevó a soluciones multi-`tsconfig`. Esta tanda evita que ese proceso quede como una ejecución abierta, implícita o sin límites.

No añade información pasiva a la barra de estado.

## Problemas atacados

Antes de esta tanda el backend Compiler API:

- tenía un timeout fijo de 90 segundos;
- leía `stdout` y `stderr` completos con `readAllBytes()`;
- no imponía límite de heap a Node;
- no distinguía formalmente de dónde provenía el runtime;
- no modelaba confianza;
- no tipaba causas de fallo para el fallback;
- heredaba variables como `NODE_OPTIONS` y `NODE_PATH`;
- terminaba el proceso principal, pero no expresaba una política explícita sobre descendientes;
- permitía habilitar el compiler local del proyecto, pero esa decisión no quedaba representada en el runtime.

En un repositorio grande o no confiable esto podía provocar:

- consumo excesivo de memoria;
- bloqueo prolongado;
- salida externa sin cota;
- inyección de opciones Node heredadas del entorno;
- dificultad para explicar por qué se usó un runtime concreto;
- fallback heurístico con mensajes de texto no estructurados.

## Modelo de procedencia

Se añade `TypeScriptCompilerApiRuntimeOrigin`:

```text
MANAGED_CONFIGURATION
EXPLICIT_OVERRIDE
GLOBAL_INSTALLATION
PROJECT_LOCAL
UNKNOWN
```

La procedencia forma parte del runtime concreto y llega al descriptor/capability del backend.

### Orden de descubrimiento

```text
1. configuración administrada DMS
2. override explícito
3. instalación global
4. dependencia local del proyecto, solo con opt-in
```

No se descargan dependencias.

## Modelo de confianza

Se añade `TypeScriptCompilerApiRuntimeTrust`:

```text
MANAGED
USER_CONFIGURED
SYSTEM_DISCOVERED
PROJECT_APPROVED
UNTRUSTED
```

Un runtime `UNTRUSTED` no puede anunciar capacidad ejecutable aunque la versión coincida exactamente.

Esto separa dos preguntas que antes estaban mezcladas:

```text
¿la versión sirve?
¿la política permite ejecutar ese runtime?
```

Ambas deben ser verdaderas.

## Runtime administrado

Se reservan propiedades de configuración para un runtime elegido conscientemente por DMS o por una futura GUI:

```text
dms.typescript.managed.nodeExecutable
DMS_TYPESCRIPT_MANAGED_NODE_EXECUTABLE

dms.typescript.managed.module
DMS_TYPESCRIPT_MANAGED_MODULE
```

Una configuración administrada válida produce:

```text
origin = MANAGED_CONFIGURATION
trust  = MANAGED
```

Esta tanda no descarga Node ni TypeScript y no implementa todavía la persistencia GUI del perfil. Eso pertenece a las tandas de catálogo/configuración posteriores.

## Compiler local del proyecto

Sigue deshabilitado por defecto.

Solo se considera cuando existe opt-in:

```text
dms.typescript.allowProjectLocalCompiler=true
DMS_TYPESCRIPT_ALLOW_PROJECT_LOCAL_COMPILER=true
```

Si se usa:

```text
origin = PROJECT_LOCAL
trust  = PROJECT_APPROVED
```

La apertura de un repositorio no basta por sí sola para ejecutar su copia local de TypeScript.

## Política de ejecución

Se añade `TypeScriptCompilerApiExecutionPolicy` con límites explícitos:

- timeout total;
- heap máximo de Node mediante `--max-old-space-size`;
- máximo de archivos por solicitud;
- máximo de bytes del request JSON;
- máximo de `stdout`;
- máximo de `stderr`;
- saneamiento del entorno;
- terminación de procesos descendientes.

Defaults actuales:

```text
timeout              90 s
heap Node            768 MiB
archivos             20 000
request JSON         16 MiB
stdout               64 MiB
stderr                2 MiB
sanitize environment true
terminate descendants true
```

Los overrides leídos desde sistema están acotados para impedir valores absurdos o negativos.

## Variables de configuración de ejecución

```text
dms.typescript.analysis.timeoutSeconds
DMS_TYPESCRIPT_ANALYSIS_TIMEOUT_SECONDS

dms.typescript.analysis.maxOldSpaceMb
DMS_TYPESCRIPT_ANALYSIS_MAX_OLD_SPACE_MB

dms.typescript.analysis.maxFiles
DMS_TYPESCRIPT_ANALYSIS_MAX_FILES

dms.typescript.analysis.maxRequestBytes
DMS_TYPESCRIPT_ANALYSIS_MAX_REQUEST_BYTES

dms.typescript.analysis.maxStdoutBytes
DMS_TYPESCRIPT_ANALYSIS_MAX_STDOUT_BYTES

dms.typescript.analysis.maxStderrBytes
DMS_TYPESCRIPT_ANALYSIS_MAX_STDERR_BYTES

dms.typescript.analysis.sanitizeEnvironment
DMS_TYPESCRIPT_ANALYSIS_SANITIZE_ENVIRONMENT

dms.typescript.analysis.terminateDescendants
DMS_TYPESCRIPT_ANALYSIS_TERMINATE_DESCENDANTS
```

## Política de sondeo

`TypeScriptCompilerApiRuntimePolicy` controla por separado los procesos cortos usados para descubrir Node/npm/TypeScript:

- timeout de sondeo;
- máximo de salida;
- opt-in del compiler local;
- saneamiento de entorno;
- terminación de descendientes.

Variables:

```text
dms.typescript.runtime.probeTimeoutSeconds
DMS_TYPESCRIPT_RUNTIME_PROBE_TIMEOUT_SECONDS

dms.typescript.runtime.maxProbeOutputBytes
DMS_TYPESCRIPT_RUNTIME_MAX_PROBE_OUTPUT_BYTES

dms.typescript.runtime.sanitizeEnvironment
DMS_TYPESCRIPT_RUNTIME_SANITIZE_ENVIRONMENT

dms.typescript.runtime.terminateDescendants
DMS_TYPESCRIPT_RUNTIME_TERMINATE_DESCENDANTS
```

## Saneamiento del entorno Node

Antes de ejecutar Node/npm, la política segura elimina variables capaces de alterar la carga del proceso, entre ellas:

```text
NODE_OPTIONS
NODE_PATH
NODE_REPL_HISTORY
TS_NODE_*
NODE_DEBUG*
NODE_EXTRA_CA_CERTS
```

Además fija:

```text
NO_COLOR=1
FORCE_COLOR=0
```

La ejecución sigue usando `ProcessBuilder` con argumentos directos. No se introduce shell para construir comandos.

La eliminación de `NODE_OPTIONS` es especialmente importante porque esa variable puede inyectar opciones como `--require` en cada proceso Node hijo.

## Salidas acotadas

Se sustituye la lectura ilimitada por streams acotados.

```text
stdout > maxStdoutBytes
    -> matar proceso/descendientes
    -> STDOUT_LIMIT

stderr > maxStderrBytes
    -> matar proceso/descendientes
    -> STDERR_LIMIT
```

Esto evita que un proceso ruidoso haga crecer la memoria de DMS sin límite.

## Cancelación y timeout

Si el hilo es interrumpido:

```text
CANCELLED
```

Si se agota el tiempo:

```text
TIMEOUT
```

En ambos casos se termina el proceso externo y, según política, sus descendientes.

## Fallos tipados

Se añaden causas estables:

```text
START_FAILURE
REQUEST_LIMIT
FILE_LIMIT
TIMEOUT
CANCELLED
STDOUT_LIMIT
STDERR_LIMIT
OUTPUT_READ_FAILURE
EMPTY_OUTPUT
INVALID_PROTOCOL
PROCESS_EXIT
```

El fallback heurístico conserva el motivo:

```text
[TIMEOUT] ...
[STDOUT_LIMIT] ...
```

Esto permite que una futura interfaz muestre solo avisos realmente accionables sin llenar la barra de estado con información pasiva.

## Fallback

La política no elimina el comportamiento anti-lienzo-vacío del importador.

```text
Compiler API falla
    -> causa tipada
    -> fallback heurístico explícito
    -> warning auditable
    -> modelo parcial cuando sea posible
```

No se oculta la degradación.

## Tests añadidos

- defaults y validación de límites;
- saneamiento de variables Node;
- overrides booleanos inválidos conservan defaults seguros;
- compiler local deshabilitado por defecto;
- runtime administrado con origen/confianza correctos;
- rechazo de runtime no confiable;
- límite de archivos antes de iniciar proceso externo;
- límite del request JSON antes de iniciar proceso externo;
- timeout real de un módulo Compiler API colgado;
- aborto por exceso de `stdout`;
- fallback heurístico tras timeout con razón estable `[TIMEOUT]`.

## Límites conscientes

Esta tanda no implementa:

- descarga automática de Node o TypeScript;
- firma criptográfica del runtime;
- sandbox de sistema operativo;
- contenedores;
- persistencia GUI de perfiles;
- selección visual de runtime.

Esos problemas no deben fingirse como resueltos. El objetivo aquí es una frontera de proceso explícita, acotada y auditable sobre la infraestructura actual.
