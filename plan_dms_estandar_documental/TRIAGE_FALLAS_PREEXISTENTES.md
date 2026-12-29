# Triage de fallas pre-existentes de baseline

Estado: 21 fallas (14 fallas + 7 errores) al inicio del trabajo (2026-12-28). **Ninguna es un test obsoleto**; se agrupan en cuatro causas reales.

## 1. Python 3.13 / entorno (9)

- Errores (7): `Tanda045PythonHttpCrossStackIntegrationTest`, `PythonDjangoOrmSemanticEnricherTest` (4), `PythonFastApiHttpSemanticEnricherTest` (2).
- Paridad (2): `SourceCodeCompatibilityParityCorpusTest`, `Tanda046CompatibilityParityCorpusRegressionTest` (caso `python-3.13-core`).

Causa: el motor de análisis de Python no resuelve del todo Python 3.13 (`Page=TYPE_ALIAS`, `Invoice` no detectados) y en este entorno el backend Python no responde. **No son obsoletos**: son un hueco real de compatibilidad Python 3.13.

## 2. Refactor pendiente (3)

- `ApplicationServicesFamilyFacadeSourceTest` — `ApplicationServices` debería exponer facades por familia.
- `ApplicationServicesTanda28RefactorSourceTest` — ídem (composición por facades).
- `GraphAutoLayoutConstructorWiringSourceTest` — el coordinador de autolayout solo debería pasarse a los comandos de grafo libre.

Causa: tests escritos "adelante" del refactor (TDD de la transición). Se corrigen al completar el refactor, no eliminándolos.

## 3. Contrato de estilo/CSS (4)

- `ArchitectureContainerTransparentStyleSourceTest` — contenedores de arquitectura como marcos transparentes en CSS.
- `Tanda69BehaviorTextRenderSourceTest` — selección activa no debe sombrear todo el nodo (ensucia el texto).
- `SequenceFragmentResizeSourceTest` — self-messages no deben renderizar rectángulos rellenos sin selección.
- `ConceptualSideDockPolishSourceTest` — estructura/propiedades del conceptual en modo side-dock embebido.

Causa: el CSS/estilo no aplica todavía el contrato esperado.

## 4. Contrato de interacción transversal (5)

- `Tanda21ConnectorEditingTransversalSourceTest` — gestos de conectores antes que la selección de fondo.
- `Tanda60BaseLayerPolicySourceTest` — capa física para nodos de fondo.
- `Tanda20UmlClassDirectDragSourceTest` — la sincronización lateral no debe refrescar el canvas durante el arrastre.
- `Tanda11UmlClassSearchDebounceSourceTest` — flush de búsqueda pendiente antes de navegar/filtrar.
- `Tanda037PreviewConfidenceSourceTest` — preview reutiliza parser neutral sin cambiar la política por defecto.

Causa: el orden de gestos/capas/refrescos no cumple aún el contrato.

## Recomendación

- **No borrar ni marcar como obsoletos**: son contratos vigentes que el código aún no cumple (refactor o estilo pendiente) y un hueco real de Python 3.13.
- Corregirlos en tandas dedicadas: primero Python 3.13, luego los refactors de facades/wiring, después CSS y gestos. No forman parte del primer corte (F0–F2).
