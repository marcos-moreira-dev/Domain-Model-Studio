# Tanda 045 — Semántica HTTP Python e integración cross-stack con TypeScript y Java

## Objetivo

Incorporar Python como backend HTTP demostrable dentro del pipeline neutral de código → UML, sin acoplar la inferencia transversal de relaciones API a FastAPI, Spring ni TypeScript.

## Contrato neutral

Los backends publican endpoints mediante:

- `ParsedCodeMetadataKeys.API_ENDPOINTS`
- formato determinista: `METHOD /path;METHOD /path`

Los clientes publican consumos mediante:

- `ParsedCodeMetadataKeys.API_CLIENT_ROUTES`

`ParsedCodeApiRelationInferencePolicy` compara ambos contratos y produce `API_CALL` con evidencia, método, ruta, tipo de coincidencia y resolución de destino.

## FastAPI certificado

Se añadió el plugin ejecutable `fastapi-http-v1` en fase `PROJECT_POST_PROCESSING`.

La detección exige evidencia acumulativa:

1. import real de `fastapi.FastAPI` o `fastapi.APIRouter`, incluidos aliases;
2. llamada constructora AST capturada en asignación (`app = FastAPI()`, `router = APIRouter(...)`);
3. decorador HTTP sobre función/método cuyo owner sea una instancia demostrada (`@router.get(...)`).

No se ejecutan imports del proyecto ni código FastAPI.

### Endpoints soportados

- `get`
- `post`
- `put`
- `delete`
- `patch`
- `options`
- `head`
- `api_route` con lista literal de métodos

`prefix` literal de `APIRouter` se combina con la ruta del decorador.

## Funciones decoradas a nivel módulo

El worker Python sigue siendo framework-neutral. Para no perder endpoints FastAPI idiomáticos, conserva temporalmente:

- funciones decoradas de módulo;
- asignaciones de módulo y provenance de llamada;
- imports y source spans.

La evidencia se representa en un contenedor sintético `python.moduleContainer=true`. El contenedor solo sobrevive al pipeline si un plugin demuestra semántica HTTP real; fixtures u otros decoradores no reconocidos no contaminan el UML.

## Integración Java + TypeScript + Python

El matcher HTTP ahora consume `API_ENDPOINTS` neutrales antes de recurrir a mappings Spring. Esto permite en un mismo proyecto:

- TypeScript → Spring/Java;
- TypeScript → FastAPI/Python;
- coexistencia de ambos backends con resolución independiente.

## Corrección transversal de rutas parametrizadas

Se corrigió una falsa coincidencia histórica: dos rutas como

- `/products/{id}`
- `/payments/{id}`

ya no se consideran compatibles solo porque su último segmento normalizado sea `{}`.

También se normalizan placeholders TypeScript `${id}` al mismo contrato de parámetro neutral.

## Catálogo y runtime

Se añadió:

- `SemanticPluginIds.FASTAPI_HTTP`
- descriptor auditable en `DefaultSemanticPluginRegistryFactory`
- binding ejecutable en `PythonSemanticPluginBindings`
- perfil `fastapi` en el catálogo semántico embebido

El runtime queda con seis plugins ejecutables y alineados con nueve perfiles de soporte semántico.

## Límites deliberados

- `include_router(..., prefix=...)` externo no se ejecuta ni se inventa;
- rutas construidas dinámicamente no se certifican;
- factories homónimas provenientes de módulos no FastAPI se rechazan;
- la inferencia HTTP sigue siendo conservadora y basada en evidencia estructural.
