# Tanda 012 — Integración `tsconfig`, project references, path aliases y TSX

## Objetivo

Hacer que el backend TypeScript Compiler API deje de construir siempre un `Program` aislado con opciones inventadas y, cuando exista configuración real, analice el módulo con el contexto del proyecto:

- `tsconfig.json` y variantes locales `tsconfig.*.json`;
- `compilerOptions` reales;
- `baseUrl` y `paths`;
- project references;
- configuración JSX/TSX;
- imports resueltos mediante el `TypeChecker` y la resolución de módulos de TypeScript;
- fallback standalone explícito cuando no exista `tsconfig`.

La tanda no añade información pasiva a la barra de estado.

## Problema previo

Tanda 011 ya usaba un `Program` real del Compiler API, pero lo construía así conceptualmente:

```text
archivos escaneados
    + opciones genéricas DMS
    -> ts.createProgram(...)
```

Eso era AST real, pero no todavía el proyecto TypeScript real. Se perdían decisiones como:

```json
{
  "compilerOptions": {
    "baseUrl": ".",
    "paths": {
      "@domain/*": ["src/domain/*"]
    },
    "jsx": "react-jsx"
  }
}
```

Por tanto, un import como:

```ts
import { Product as DomainProduct } from '@domain/product';
```

podía quedar registrado solo como un módulo textual externo, aunque `@domain/*` apuntara a un tipo interno del proyecto.

## Flujo nuevo

```text
SourceRoot + archivos solicitados
        |
        v
Descubrimiento conservador de tsconfig
        |
        +--> tsconfig.json local
        |
        +--> tsconfig.*.json local si no existe el canónico
        |       -> selección por cobertura de archivos solicitados
        |
        +--> ts.findConfigFile(...) como fallback ascendente
        |
        +--> ninguno
                -> modo STANDALONE
        |
        v
TypeScript readConfigFile
        |
        v
parseJsonConfigFileContent
        +--> compilerOptions
        +--> files/include/exclude
        +--> paths/baseUrl
        +--> jsx
        +--> projectReferences
        |
        v
Reference graph conservador
        |
        v
createProgram({
  rootNames,
  options,
  projectReferences,
  configFileParsingDiagnostics
})
        |
        v
TypeChecker + AST
        |
        +--> estructura
        +--> imports resueltos
        +--> aliases internos
        +--> TSX
        |
        v
modelo neutral V2
```

## Autoridad del `tsconfig`

Cuando el config se puede leer:

- se usan sus `compilerOptions`;
- DMS fuerza únicamente `noEmit=true` porque el análisis no debe generar artefactos;
- los archivos solicitados por el pipeline se agregan al contexto para evitar que un archivo importable quede fuera solo por diferencias entre el escaneo DMS y `include/exclude`;
- los archivos del config siguen siendo contexto del `Program` aunque DMS solo materialice en el modelo los archivos solicitados.

Esto separa dos conceptos:

```text
archivos del Program/contexto
!=
archivos que DMS convierte a ParsedCodeType
```

La separación evita que abrir un módulo expanda silenciosamente el diagrama con todo un monorepo.

## Descubrimiento de configuración

Orden implementado:

1. override explícito `DMS_TYPESCRIPT_TSCONFIG` si existe;
2. `tsconfig.json` local;
3. variantes locales `tsconfig.*.json`;
4. `ts.findConfigFile(...)` ascendente;
5. modo standalone.

Cuando solo existen variantes como:

```text
tsconfig.app.json
tsconfig.lib.json
```

se evalúa cobertura respecto a los archivos solicitados y se selecciona conservadoramente la variante con mejor cobertura.

## Project references

Se recorren referencias declaradas por TypeScript:

```json
{
  "references": [
    { "path": "../shared" }
  ]
}
```

La implementación:

- conserva `projectReferences` en `createProgram`;
- resuelve rutas de config referenciadas;
- recorre referencias anidadas con control de ciclos;
- registra archivos de proyectos referenciados como contexto interno permitido para resolución simbólica;
- limita el recorrido a 128 configs como salvaguarda conservadora;
- no agrega automáticamente todos los tipos referenciados al diagrama.

Así, un módulo `app` puede resolver un símbolo de `shared` sin inflar silenciosamente el modelo importado.

## Path aliases y resolución simbólica

Con:

```json
{
  "compilerOptions": {
    "baseUrl": ".",
    "paths": {
      "@domain/*": ["src/domain/*"]
    }
  }
}
```

más:

```ts
import { Product as DomainProduct } from '@domain/product';
```

el backend usa:

- `ts.resolveModuleName`;
- `TypeChecker.getSymbolAtLocation`;
- `TypeChecker.getAliasedSymbol`.

Si el símbolo termina en un archivo interno del proyecto, el import neutral se convierte en evidencia interna real:

```text
alias: DomainProduct
qualifiedName: src.domain.Product
```

Esto permite que `ParsedCodeTypeResolver` resuelva después una relación:

```text
Service.product : DomainProduct
```

contra:

```text
src.domain.Product
```

sin adivinar por simple name.

### Reexports

El uso del `TypeChecker` permite seguir aliases de símbolo en lugar de limitarse al texto del `moduleSpecifier`. Esto mejora casos donde un símbolo llega mediante un `index.ts` o un alias local.

### Límite de confianza

No se convierte un paquete de `node_modules` en tipo interno solo porque el compiler pueda resolverlo. Para considerarlo interno debe pertenecer al contexto del proyecto o a una raíz referenciada reconocida.

## TSX

`SourceLanguage.TYPESCRIPT` ya reconocía `.tsx`; esta tanda conecta esa extensión con el contexto real del compiler.

### Con `tsconfig`

Se respeta, por ejemplo:

```json
{
  "compilerOptions": {
    "jsx": "react-jsx"
  }
}
```

El modo queda trazado como metadata neutral.

### Sin `tsconfig`

El modo standalone detecta archivos `.tsx` y usa `JsxEmit.Preserve` para no producir un proyecto vacío por tratar TSX como TS convencional.

## Trazabilidad añadida al modelo neutral

Nuevas claves de `ParsedCodeMetadataKeys`:

- `TYPESCRIPT_PROJECT_CONFIG_MODE`
- `TYPESCRIPT_CONFIG_PATH`
- `TYPESCRIPT_BASE_URL`
- `TYPESCRIPT_PATH_ALIASES`
- `TYPESCRIPT_PROJECT_REFERENCES`
- `TYPESCRIPT_JSX_MODE`
- `TYPESCRIPT_MODULE_RESOLUTION`
- `TYPESCRIPT_CONTEXT_FILE_COUNT`

Modos principales:

```text
TSCONFIG
STANDALONE
STANDALONE_FALLBACK
```

La información vive en metadata auditable de importación. No se muestra pasivamente en la barra de estado.

## Warnings

Se reportan warnings cuando existe algo accionable:

- error al leer/parsing config;
- diagnóstico de project reference;
- fallback a configuración standalone por fallo real.

La mera ausencia de `tsconfig` no genera ruido: es un modo válido y queda trazado como `STANDALONE`.

## Tests añadidos

### `TypeScriptCompilerApiTsconfigIntegrationTest`

Cubre seis escenarios:

1. `paths` + `baseUrl` resuelven un alias importado hacia el tipo interno correcto;
2. project reference queda trazada y disponible para resolver símbolos internos;
3. TSX respeta `jsx: react-jsx`;
4. TSX sin config usa modo standalone auditable y no devuelve salida vacía;
5. un `tsconfig.json` malformado activa fallback standalone explícito sin proyecto vacío;
6. una variante local `tsconfig.app.json` se selecciona cuando no existe `tsconfig.json`.

El primer test normaliza además el proyecto y verifica que la relación termine con `TARGET_QUALIFIED_NAME` correcto, no solo que el import textual se vea bonito.

## Validación focalizada de la tanda

Realizada en el entorno de construcción:

- `node --check` del backend CJS;
- compilación JDK 21 de `application/sourcecode`;
- compilación JDK 21 de `infrastructure/sourcecode`;
- compilación sintáctica del test nuevo;
- 6/6 tests nuevos de Tanda 012 mediante runner local equivalente;
- 7/7 regresiones focalizadas de Tanda 011;
- 9/9 regresiones del motor TypeScript fuerte de Tanda 005;
- 10/10 regresiones version-aware de Tanda 009;
- 7/7 regresiones núcleo de registry/pipeline/Java.

No se pudo ejecutar `mvn test` porque el entorno no dispone de Maven y el repositorio no contiene `mvnw`.

## Limitaciones conscientes

1. Un solution-style `tsconfig.json` puede referenciar proyectos con opciones distintas. El `Program` principal conserva project references, pero DMS todavía no crea un backend independiente por cada config referenciado.
2. La superficie de selección manual de `tsconfig` aún no existe en GUI; el override actual es técnico.
3. El proceso Node todavía usa límites fijos y no un runtime TypeScript administrado por DMS.
4. No se modelan componentes funcionales React como clases UML solo por existir JSX; esta tanda fortalece parsing/contexto, no inventa semántica de framework.
5. Frameworks con transformaciones de compilación propias seguirán necesitando plugins semánticos versionados.

Estas limitaciones justifican las tandas posteriores de runtime administrado, toolchains, perfiles GUI y plugins de framework.
