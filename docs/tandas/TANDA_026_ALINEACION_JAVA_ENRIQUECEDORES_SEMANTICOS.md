# Tanda 026 — Alineación Java: enriquecedores Spring, JPA y Lombok

## Objetivo

Separar la extracción estructural Java de la semántica opcional de frameworks, conservando `javac`/Tree API como fuente primaria.

## Flujo resultante

```text
Java source
  -> JavaCompiler / JavacTask / Tree API
  -> JavaAstModelExtractor (estructura del lenguaje)
  -> JavaSpringSemanticEnricher
  -> JavaJpaSemanticEnricher
  -> JavaLombokSemanticEnricher
  -> modelo neutral con evidencia y confianza
```

Los enriquecedores no reemplazan el AST. Solo interpretan señales explícitas ya presentes en anotaciones o miembros.

## Responsabilidades

### JavaSpringSemanticEnricher

- estereotipos `@RestController`, `@Controller`, `@Service`, `@Repository`, `@Component`;
- endpoints de mappings explícitos;
- rutas base y metadatos HTTP;
- facetas con evidencia `ANNOTATION` y alcance declarado.

### JavaJpaSemanticEnricher

- `@Entity` y `@Embeddable`;
- atributos de relación JPA;
- multiplicidades explícitas;
- metadatos `mappedBy`, `optional`, `orphanRemoval`, etc.;
- facetas con alcance `jpa-entity-relations`.

### JavaLombokSemanticEnricher

- perfiles Lombok;
- constructores sintéticos explícitamente marcados;
- factory `builder()` sintética;
- política `hide-by-default`;
- procedencia `generatedBy=lombok`.

## Política transversal 025

Las facetas estructurales declaran:

- `semanticEvidenceKind=ANNOTATION`;
- `semanticSupportLevel=STRUCTURAL_SEMANTICS_SUPPORTED`;
- un `semanticSupportScope` concreto.

Esto evita confundir "tecnología detectada" con "semántica comprendida".

## Compatibilidad

La tanda preserva los contratos previos de Spring endpoints, JPA ownership/multiplicity y miembros sintéticos Lombok. La refactorización completa del extractor genérico queda para la tanda estructural final; esta tanda elimina únicamente las responsabilidades de frameworks identificadas.
