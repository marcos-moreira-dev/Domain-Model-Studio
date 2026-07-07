package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ParsedCodeProjectNormalizerTypeResolutionTest {

    @Test
    void normalizerShouldWriteAmbiguousResolutionMetadataInsteadOfChoosingRandomTarget() {
        ParsedCodeType orderService = type("com.acme.orders.OrderService", "OrderService", "com.acme.orders", List.of());
        ParsedCodeType sharedUser = type("com.acme.shared.User", "User", "com.acme.shared", List.of());
        ParsedCodeType legacyUser = type("com.acme.legacy.User", "User", "com.acme.legacy", List.of());
        ParsedCodeRelation relation = new ParsedCodeRelation("r1", orderService.id(), "User",
                ParsedCodeRelationKind.ASSOCIATION, "Campo User detectado.", Map.of());

        ParsedCodeProject normalized = new ParsedCodeProjectNormalizer().normalize(project(
                List.of(orderService, sharedUser, legacyUser), List.of(relation)));

        ParsedCodeRelation normalizedRelation = normalized.relations().stream()
                .filter(candidate -> candidate.id().equals("r1"))
                .findFirst()
                .orElseThrow();
        assertFalse(normalizedRelation.isResolved());
        assertEquals("ambiguous", normalizedRelation.metadata().get(ParsedCodeMetadataKeys.TYPE_RESOLUTION_STATUS));
        assertTrue(normalizedRelation.metadata().get(ParsedCodeMetadataKeys.TYPE_RESOLUTION_CANDIDATES)
                .contains("com.acme.shared.User"));
        assertTrue(normalizedRelation.metadata().get(ParsedCodeMetadataKeys.TYPE_RESOLUTION_CANDIDATES)
                .contains("com.acme.legacy.User"));
    }

    @Test
    void normalizerShouldResolveThroughExplicitImportAndKeepMapperTargetMetadata() {
        ParsedCodeType orderService = type("com.acme.orders.OrderService", "OrderService", "com.acme.orders",
                List.of(ParsedCodeImport.simple("com.acme.shared.User")));
        ParsedCodeType sharedUser = type("com.acme.shared.User", "User", "com.acme.shared", List.of());
        ParsedCodeType legacyUser = type("com.acme.legacy.User", "User", "com.acme.legacy", List.of());
        ParsedCodeRelation relation = new ParsedCodeRelation("r1", orderService.id(), "User",
                ParsedCodeRelationKind.ASSOCIATION, "Campo User detectado.", Map.of());

        ParsedCodeProject normalized = new ParsedCodeProjectNormalizer().normalize(project(
                List.of(orderService, sharedUser, legacyUser), List.of(relation)));

        ParsedCodeRelation normalizedRelation = normalized.relations().stream()
                .filter(candidate -> candidate.id().equals("r1"))
                .findFirst()
                .orElseThrow();
        assertTrue(normalizedRelation.isResolved());
        assertEquals(sharedUser.id(), normalizedRelation.metadata().get(ParsedCodeMetadataKeys.TARGET_TYPE_ID));
        assertEquals("explicit-import", normalizedRelation.metadata().get(ParsedCodeMetadataKeys.TYPE_RESOLUTION_STRATEGY));
    }

    private ParsedCodeProject project(List<ParsedCodeType> types, List<ParsedCodeRelation> relations) {
        return new ParsedCodeProject("Resolver corpus", List.of(
                new ParsedCodeSourceRoot("root", "Backend", Path.of("src/main/java"), SourceRootKind.BACKEND,
                        List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA)))
        ), List.of(), types, relations, List.of());
    }

    private ParsedCodeType type(String qualifiedName, String simpleName, String packageName, List<ParsedCodeImport> imports) {
        return new ParsedCodeType("root:" + qualifiedName, "root", "", qualifiedName, simpleName,
                ParsedCodeTypeKind.CLASS, Path.of(simpleName + ".java"), packageName, List.of(), List.of(),
                Map.of(ParsedCodeMetadataKeys.LANGUAGE, "java"), imports, null, List.of(), List.of(), List.of(),
                null, null);
    }
}
