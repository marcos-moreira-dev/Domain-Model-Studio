# Contratos transversales y deuda abierta — bloque 056–076

Estado: **vigente**.

Este documento es el contrato de continuidad para las tandas siguientes. Resume invariantes que no deben romperse al implementar 067–076.

## 1. Modelo y sesión

- El modelo neutral importado puede permanecer en memoria mediante `SourceRepositorySession`.
- La sesión es efímera y debe cerrarse con el ciclo de vida del proyecto/pestaña.
- Un refresco exitoso sustituye el `SourceCodeParseOutcome` de forma atómica.
- Una sesión cerrada no acepta lecturas.

## 2. Identidad semántica

- Los IDs UML estables son esenciales para preservar layout.
- No generar IDs aleatorios por render.
- Proxies de zoom deben apuntar a identidades semánticas conocidas.

## 3. Refresco y layout manual

- `VisualLayoutService.reconcile()` es el camino normal para actualizar sin destruir posiciones.
- La regeneración destructiva no debe ejecutarse automáticamente tras refresco.
- Elementos nuevos reciben layout; existentes conservan posición cuando su ID sigue vivo.

## 4. Semantic zoom

- Zoom cambia representación, no existencia del modelo.
- Filtro, vista y agregación por zoom son conceptos distintos.
- La UI debe informar cada reducción.
- 068 corrige la desaparición aparente de topología y la cobertura ambigua; 069 añade persistencia espacial por nivel, anclas de módulo y transiciones sin relayout global por frame.

## 5. Métrica de tamaño de fuente

- `sourcePhysicalLineCount` significa líneas físicas.
- No presentarla como complejidad.
- Umbrales por defecto: 500/800.
- Preferencias persistentes.
- Indicadores discretos, no rellenos alarmistas.

## 6. GUI transversal

- Diálogos deben aplicar tema global mediante soporte común.
- No duplicar CSS local sin necesidad.
- `Aviso` y `Crítico` deben mantener contraste legible en negro.
- Combos de dominio deben usar labels humanos, no `toString()` técnicos.

## 7. Exportación

- PNG pequeño: optimización transversal 064.
- Raster grande: planning 065 antes de reservar bitmap completo.
- `TiledJavaFxPngExporter` y `StreamingPngWriter` son infraestructura compartida.
- No reintroducir rutas PNG locales por comodidad.
- Compresión y calidad de composición son problemas distintos.

## 8. Layout

- No solapar cajas es condición necesaria, no suficiente.
- Herencia/realización deben dominar el esqueleto.
- Dependencias débiles no deben fabricar megacomponentes.
- Paquetes requieren layout local y packing global.
- 070 ya prioriza backbone UML, familias semánticas y orden estructural; 071–072 deben medir y reducir cruces/longitud, no solo bounding boxes.

## 9. Threading

Estado:

- 067 movió preview, generación y preparación inicial a un pipeline asíncrono con progreso y cancelación;
- la virtualización de render masivo quedó aplicada en 075; la evidencia E2E con repositorios reales permanece para 076;
- ninguna tanda posterior debe reintroducir trabajo pesado síncrono en FX thread.

## 10. Evidencia manual abierta

Capturas del 5 de julio de 2026 mostraron:

1. ventana `No responde` durante trabajo pesado;
2. paquetes que parecen desaparecer/reaparecer con zoom;
3. indicador de cobertura difícil de interpretar;
4. layout con grandes líneas verticales;
5. exportación PNG enorme y visualmente desordenada;
6. clases separadas pero no organizadas como UML profesional.

Estas observaciones se consideran requisitos de 067–076, no simples preferencias cosméticas.

## 11. Validación

- No relajar tests para hacer pasar una implementación defectuosa.
- Cuando un test viejo contradiga una arquitectura nueva vigente, migrar el test de forma explícita y documentada.
- Distinguir validación focalizada de suite completa.
- No declarar suite completa aprobada si no fue ejecutada.

## 12. Documentación

- Toda tanda nueva se documenta en `docs/tandas/`.
- No crear tandas en otras subcarpetas.
- Documentación temática puede permanecer en su familia.
- Este directorio se mantiene con índice maestro.
