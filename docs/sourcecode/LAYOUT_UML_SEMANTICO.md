# Layout UML semántico — estado vivo

Documento vigente para la organización automática de UML Clases importado desde código.
Sustituye las bitácoras separadas de las Tandas 051–056.

## Pipeline actual

1. **Raíces semánticas y estructurales**
   - prioriza puntos de entrada explícitos;
   - usa nodos sin dependencias entrantes cuando aportan estructura;
   - conserva jerarquías UML como señal de alto valor.
2. **Recorrido reproducible**
   - BFS determinista desde raíces;
   - profundidad auditable por clase;
   - fallback estable para componentes no alcanzados.
3. **Ciclos y SCC**
   - Tarjan determinista;
   - auto-ciclos explícitos;
   - condensación de componentes fuertemente conexas a DAG.
4. **Jerarquía visual**
   - niveles a partir del DAG condensado;
   - orden topológico estable;
   - barridos barycenter/median y conservación del mejor orden por cruces;
   - expansión estable de SCC dentro de la capa asignada.
5. **Geometría final**
   - cajas de tamaño variable;
   - eliminación determinista de solapamientos residuales;
   - routing ortogonal con canales derivados de obstáculos y rutas simplificadas.
6. **Escalabilidad y componentes desconectadas**
   - componentes débilmente conexas en O(V+E), incluyendo clases aisladas;
   - layout jerárquico local por subgrafo;
   - medición con tamaños reales de caja;
   - packing determinista best-fit shelf con altura decreciente;
   - coordenadas packed explícitas transportadas hasta el generador visual;
   - índice espacial para la pasada residual de colisiones;
   - contexto de routing reutilizable por lote de conectores;
   - conteo de cruces por inversión Fenwick en lugar de comparación cuadrática por pares.
7. **Vista multinivel y semantic zoom**
   - tres niveles deterministas: resumen de módulos, estructura de clases y detalle UML;
   - módulos contraídos manualmente persistidos en `DiagramViewState.collapsedGroups`;
   - doble clic y controles laterales para contraer/expandir sin mutar el modelo;
   - zoom lejano contrae módulos automáticamente solo en la proyección visual;
   - relaciones internas de un módulo contraído se ocultan de la vista;
   - relaciones salientes se redirigen al módulo y se agregan por extremos y tipo;
   - la proyección conserva trazabilidad a las relaciones UML originales;
   - el detalle de miembros desaparece en nivel estructural y reaparece al acercarse;
   - el layout persistido no se reemplaza al cambiar de nivel semántico.

## Invariantes

- Mismas entradas semánticas producen el mismo plan.
- Una SCC no se rompe artificialmente entre niveles.
- Las posiciones manuales solo se reemplazan en una regeneración explícita.
- Los módulos siguen siendo contenedores; no se tratan como obstáculos equivalentes a sus hijos.
- El routing evita nodos intermedios cuando existe una ruta ortogonal libre.
- La documentación es viva: no se conservan bitácoras Markdown por tanda cuando este documento ya cubre el estado vigente.
- Componentes desconectadas conservan su jerarquía interna y no se solapan después del packing.
- Reordenar clases o relaciones no cambia el plan packed final.
- La pasada de seguridad de colisiones no barre linealmente todos los nodos ya colocados.
- Un lote de relaciones UML reutiliza índices de nodos y mapa de obstáculos.
- Contraer módulos o cruzar umbrales de semantic zoom no modifica el modelo UML ni las coordenadas persistidas.
- Las relaciones agregadas conservan los IDs de origen que justifican la proyección visual.

## Evidencia de escala de la Tanda 055

- fixture controlado de 300 clases en 30 subgrafos sin solapamiento entre componentes;
- determinismo verificado al invertir orden de clases y relaciones;
- integración visual con 120 clases desconectadas dentro de un mismo módulo;
- fallback anterior conservado para referencias sin coordenadas packed.

## Próximos escalones

- indicadores visuales configurables de tamaño de archivo fuente;
- sesión efímera de repositorio y modelo neutral residente en memoria;
- refresco semántico preservando layout.
