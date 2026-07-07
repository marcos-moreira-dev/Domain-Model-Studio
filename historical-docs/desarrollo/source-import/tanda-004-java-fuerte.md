# Tanda 004 - Java fuerte para importación código → UML Clases

Esta tanda fortalece el motor Java sin tocar el renderizado del diagrama de clases ni la exportación. El objetivo es que el parser basado en `javac` produzca un modelo neutral más semántico, auditable y preparado para frameworks.

## Cambios principales

- Se enriqueció `JavaAstModelExtractor` para llenar el modelo neutral V2 con:
  - `ParsedCodeAnnotation` con argumentos simples de anotaciones Java.
  - `ParsedCodeModifier` en tipos y miembros.
  - `ParsedCodeFrameworkFacet` para Spring, JPA, Lombok y records Java.
  - `ParsedCodeConfidence` explícita en tipos, miembros y relaciones.
- Se añadieron metadatos semánticos para Spring Boot:
  - `@RestController`, `@Controller`, `@Service`, `@Repository`, `@Component`.
  - Endpoints desde `@RequestMapping`, `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `@PatchMapping`.
  - Consolidación en `apiEndpoints` para vistas de preview/importación.
- Se añadieron perfiles prudentes de Lombok:
  - Detección de `@Data`, `@Value`, `@Getter`, `@Setter`, `@Builder`, `@RequiredArgsConstructor`, `@AllArgsConstructor`, `@NoArgsConstructor`.
  - Miembros sintéticos para constructores/factory builder cuando aportan semántica.
  - Política `hide-by-default` para evitar que Lombok ensucie el UML por defecto.
- Se fortaleció JPA:
  - Detección de `@Entity`, `@Embeddable`, `@OneToMany`, `@ManyToOne`, `@OneToOne`, `@ManyToMany`, `@Embedded`, `@ElementCollection`, `@JoinColumn`.
  - Conservación de argumentos como `mappedBy`, `orphanRemoval`, `cascade`, `optional`.
  - Multiplicidad neutral en relaciones: `0..*`, `1`, `0..1` cuando hay evidencia suficiente.
- Se marcó soporte explícito para records Java:
  - Tipo `RECORD`.
  - Componentes como campos con metadato `recordComponent=true`.
  - Faceta `java:record`.
- Se agregaron dependencias desde firmas de métodos y constructores:
  - Parámetros.
  - Tipos de retorno.
  - Constructores sintéticos Lombok.

## Tests agregados

- `JavaSourceCodeParserSemanticProfileTest`
  - Spring endpoints + Lombok + records.
  - JPA ownership + multiplicidad + argumentos de anotaciones.

## Validación local disponible en este entorno

Este entorno no tiene Maven ni Maven Wrapper, por eso no se pudo ejecutar `mvn test`.

Sí se validó lo siguiente con JDK 21:

- Compilación de los paquetes `application/sourcecode` e `infrastructure/sourcecode` con `javac --release 21`.
- Runner local mínimo `JavaT4RegressionRunner` para verificar:
  - Endpoints Spring.
  - Constructor sintético Lombok.
  - Componentes de record.
  - Dependencias por firmas.
  - Relaciones JPA con composición/agregación y multiplicidad.

## Decisión de diseño

Lombok no se expande como si fuera código escrito a mano. Se marca como generación sintética y se conserva la evidencia. La vista UML puede ocultar esos miembros por defecto y mostrar una versión detallada si el usuario lo pide.
