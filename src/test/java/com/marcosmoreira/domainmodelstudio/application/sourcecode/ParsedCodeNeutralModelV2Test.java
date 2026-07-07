package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ParsedCodeNeutralModelV2Test {

    @Test
    void v1ConstructorsShouldPopulateAuditableV2Defaults() {
        ParsedCodeMember member = new ParsedCodeMember("m1", ParsedCodeMemberKind.FIELD, "items", "List<Pedido>",
                "private List<Pedido> items", ParsedCodeVisibility.PRIVATE, List.of("@OneToMany"),
                Map.of(ParsedCodeMetadataKeys.PARSER_CONFIDENCE, "90"));
        ParsedCodeType type = new ParsedCodeType("backend:PedidoService", "backend", "backend:app",
                "com.acme.PedidoService", "PedidoService", ParsedCodeTypeKind.CLASS, Path.of("PedidoService.java"),
                "com.acme", List.of(member), List.of("@Service"),
                Map.of(ParsedCodeMetadataKeys.SYNTHETIC, "false", ParsedCodeMetadataKeys.PARSER_CONFIDENCE, "high"));

        assertTrue(type.hasAnnotation("Service"));
        assertEquals(ParsedCodeConfidence.HIGH, type.confidence());
        assertFalse(type.isSynthetic());
        assertTrue(type.annotationDetails().getFirst().matches("Service"));
        assertEquals("List<Pedido>", member.typeRef().rawText());
        assertTrue(member.typeRef().collectionLike());
        assertTrue(member.hasAnnotation("OneToMany"));
        assertEquals(ParsedCodeConfidence.HIGH, member.confidence());
    }

    @Test
    void v2TypeShouldKeepImportsModifiersStereotypesFrameworkFacetsAndSourceSpan() {
        ParsedCodeType type = new ParsedCodeType("backend:Producto", "backend", "backend:domain",
                "com.acme.Producto", "Producto", ParsedCodeTypeKind.CLASS, Path.of("src/Producto.java"), "com.acme",
                List.of(), List.of(), Map.of(), List.of(ParsedCodeImport.simple("java.util.List")),
                List.of(new ParsedCodeAnnotation("Entity", Map.of("name", "productos"), "@Entity(name = \"productos\")",
                        ParsedCodeSourceSpan.line(Path.of("src/Producto.java"), 7))),
                List.of(ParsedCodeModifier.PUBLIC), List.of("entity"),
                List.of(ParsedCodeFrameworkFacet.of("jpa", "entity")),
                new ParsedCodeSourceSpan(Path.of("src/Producto.java"), 7, 1, 31, 2), ParsedCodeConfidence.HIGH);

        assertEquals("java.util.List", type.imports().getFirst().qualifiedName());
        assertTrue(type.hasModifier(ParsedCodeModifier.PUBLIC));
        assertTrue(type.hasStereotype("ENTITY"));
        assertTrue(type.hasFrameworkFacet("jpa", "entity"));
        assertEquals("src/Producto.java:L7-31", type.sourceSpan().compactLabel());
        assertTrue(type.hasAnnotation("Entity"));
    }

    @Test
    void relationShouldKeepEvidenceMultiplicityAndResolvedState() {
        ParsedCodeRelation relation = new ParsedCodeRelation("r1", "backend:Pedido", "Producto",
                ParsedCodeRelationKind.ASSOCIATION, "Campo productos", Map.of(ParsedCodeMetadataKeys.RESOLVED, "true"),
                ParsedCodeTypeRef.fromRaw("List<Producto>"),
                List.of(ParsedCodeRelationEvidence.of("field-type", ParsedCodeConfidence.HIGH)),
                ParsedCodeMultiplicity.one(), ParsedCodeMultiplicity.many(),
                ParsedCodeSourceSpan.line(Path.of("Pedido.java"), 12), ParsedCodeConfidence.HIGH);

        assertTrue(relation.isResolved());
        assertTrue(relation.hasEvidence());
        assertTrue(relation.targetTypeRef().collectionLike());
        assertEquals("1", relation.sourceMultiplicity().label());
        assertEquals("0..*", relation.targetMultiplicity().label());
        assertEquals("Pedido.java:L12", relation.sourceSpan().compactLabel());
    }

    @Test
    void normalizerShouldPreserveV2FieldsWhileAddingRoleMetadata() {
        ParsedCodeSourceRoot root = new ParsedCodeSourceRoot("backend", "Backend", Path.of("backend"),
                SourceRootKind.BACKEND, List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA)));
        ParsedCodeType type = new ParsedCodeType("backend:com.acme.ProductoService", "backend", "",
                "com.acme.ProductoService", "ProductoService", ParsedCodeTypeKind.CLASS, Path.of("ProductoService.java"),
                "com.acme", List.of(), List.of("@Service"), Map.of(),
                List.of(ParsedCodeImport.simple("com.acme.ProductoRepository")),
                List.of(ParsedCodeAnnotation.of("@Service")), List.of(ParsedCodeModifier.PUBLIC), List.of("service"),
                List.of(ParsedCodeFrameworkFacet.of("spring", "service")), ParsedCodeSourceSpan.line(Path.of("ProductoService.java"), 4),
                ParsedCodeConfidence.HIGH);

        ParsedCodeProject normalized = new ParsedCodeProjectNormalizer().normalize(new ParsedCodeProject("demo",
                List.of(root), List.of(), List.of(type), List.of(), List.of()));

        ParsedCodeType normalizedType = normalized.types().getFirst();
        assertEquals(type.imports(), normalizedType.imports());
        assertEquals(type.annotationDetails(), normalizedType.annotationDetails());
        assertEquals(type.frameworkFacets(), normalizedType.frameworkFacets());
        assertEquals(type.sourceSpan(), normalizedType.sourceSpan());
        assertEquals("backend-service", normalizedType.metadata().get(ParsedCodeMetadataKeys.ROLE));
    }
}
